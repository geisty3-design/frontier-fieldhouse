import {
  FieldhouseState,
  FrontierUnit,
  TrustedLeaderSender,
  UnitContactEntry,
  Wave1OnboardingState,
} from '../types';
import { EMPTY_OFFICIAL_UNIT_METRICS } from './officialUnitMetrics';

export const DEFAULT_ROUNDTABLE_LOCATION =
  'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547';

export const DEFAULT_WAVE1_ONBOARDING: Wave1OnboardingState = {
  trustedLeaderSenders: [],
  importedSyncKeys: [],
  deletedContactIds: [],
};

export function resolveWave1Onboarding(
  stateOrRaw?: FieldhouseState | Wave1OnboardingState | null
): Wave1OnboardingState {
  if (!stateOrRaw) return { ...DEFAULT_WAVE1_ONBOARDING };
  const raw: Partial<Wave1OnboardingState> =
    'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave1Onboarding || {}
      : (stateOrRaw as Partial<Wave1OnboardingState>);

  return {
    trustedLeaderSenders: Array.isArray(raw.trustedLeaderSenders)
      ? raw.trustedLeaderSenders.filter((s) => Boolean(s?.email?.trim()))
      : [],
    importedSyncKeys: Array.isArray(raw.importedSyncKeys)
      ? Array.from(new Set(raw.importedSyncKeys.filter(Boolean)))
      : [],
    deletedContactIds: Array.isArray(raw.deletedContactIds)
      ? Array.from(new Set(raw.deletedContactIds.filter(Boolean)))
      : [],
  };
}

// ============================================================================
// WAVE 1 ITEM 5: SMART GMAIL / CALENDAR DEDUPLICATION & TRUSTED LEADER MEMORY
// ============================================================================

export function normalizeLeaderEmail(raw: string | undefined): string {
  return (raw || '').trim().toLowerCase();
}

function normalizeSyncTitle(raw: string): string {
  return (raw || '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim()
    .slice(0, 64);
}

export function buildCalendarSyncFingerprints(candidate: {
  id: string;
  title: string;
  dateIso: string;
}): string[] {
  const keys = [`cal-id:${candidate.id}`];
  const norm = normalizeSyncTitle(candidate.title);
  if (candidate.dateIso && norm) {
    keys.push(`cal-sig:${candidate.dateIso}:${norm}`);
  }
  return keys;
}

export function buildGmailSyncFingerprints(candidate: {
  id: string;
  senderEmail: string;
  subject: string;
  dateIso: string;
}): string[] {
  const keys = [`gmail-id:${candidate.id}`];
  const email = normalizeLeaderEmail(candidate.senderEmail);
  const subj = normalizeSyncTitle(candidate.subject);
  if (candidate.dateIso && (email || subj)) {
    keys.push(`gmail-sig:${candidate.dateIso}:${email}:${subj}`);
  }
  return keys;
}

export function isCalendarCandidateAlreadySynced(
  candidate: { id: string; title: string; dateIso: string },
  state: FieldhouseState
): boolean {
  const w1 = resolveWave1Onboarding(state);
  const keySet = new Set(w1.importedSyncKeys);
  const prints = buildCalendarSyncFingerprints(candidate);
  if (prints.some((k) => keySet.has(k))) return true;

  const normTitle = normalizeSyncTitle(candidate.title);
  return state.milestones.some(
    (m) => m.date === candidate.dateIso && normalizeSyncTitle(m.title) === normTitle
  );
}

export function isGmailCandidateAlreadySynced(
  candidate: {
    id: string;
    senderEmail: string;
    senderName: string;
    subject: string;
    dateIso: string;
  },
  state: FieldhouseState
): boolean {
  const w1 = resolveWave1Onboarding(state);
  const keySet = new Set(w1.importedSyncKeys);
  const prints = buildGmailSyncFingerprints(candidate);
  if (prints.some((k) => keySet.has(k))) return true;

  const normSubj = normalizeSyncTitle(candidate.subject);
  return state.contacts.some(
    (c) =>
      c.id === `cnt-${candidate.id}` ||
      (c.contactDate === candidate.dateIso &&
        normSubj.length > 4 &&
        normalizeSyncTitle(c.strengthsObserved).includes(normSubj))
  );
}

/**
 * Looks up a trusted adult sender by email across both explicit TrustedLeaderSender memory
 * AND any real adult leader emails already entered on the 6 units' Key-3 rosters.
 */
export function findTrustedLeaderForEmail(
  rawEmail: string | undefined,
  state: FieldhouseState
): TrustedLeaderSender | null {
  const email = normalizeLeaderEmail(rawEmail);
  if (!email || !email.includes('@')) return null;

  const w1 = resolveWave1Onboarding(state);
  const explicit = w1.trustedLeaderSenders.find(
    (s) => normalizeLeaderEmail(s.email) === email
  );
  if (explicit) return explicit;

  for (const unit of state.units) {
    for (const ldr of unit.leaders) {
      if (normalizeLeaderEmail(ldr.email) === email && ldr.name.trim()) {
        return {
          email,
          name: ldr.name.trim(),
          role: ldr.role.trim() || (unit.unitType === 'Troop' ? 'Troop Key Leader' : 'Pack Key Leader'),
          targetOrgId: unit.id,
          defaultTarget: 'unit-contact',
          updatedAt: unit.updatedAt || state.updatedAt || new Date().toISOString(),
        };
      }
    }
  }

  return null;
}

export function upsertTrustedLeaderSender(
  existing: TrustedLeaderSender[],
  incoming: Omit<TrustedLeaderSender, 'updatedAt'> & { updatedAt?: string }
): TrustedLeaderSender[] {
  const email = normalizeLeaderEmail(incoming.email);
  if (!email || !email.includes('@')) return existing;

  const entry: TrustedLeaderSender = {
    email,
    name: incoming.name.trim(),
    role: incoming.role.trim() || 'Unit Leader',
    targetOrgId: incoming.targetOrgId || 'pack-307',
    defaultTarget: incoming.defaultTarget || 'unit-contact',
    updatedAt: incoming.updatedAt || new Date().toISOString(),
  };

  const filtered = existing.filter((s) => normalizeLeaderEmail(s.email) !== email);
  return [entry, ...filtered].slice(0, 120);
}

export function removeTrustedLeaderSender(
  existing: TrustedLeaderSender[],
  rawEmail: string
): TrustedLeaderSender[] {
  const email = normalizeLeaderEmail(rawEmail);
  return existing.filter((s) => normalizeLeaderEmail(s.email) !== email);
}

// ============================================================================
// WAVE 1 ITEM 6: UNSYNCED MY.SCOUTING PASTE QUEUE ("COMPUTER NIGHT TRAY")
// ============================================================================

export function getUnsyncedMyScoutingContacts(
  contacts: UnitContactEntry[]
): UnitContactEntry[] {
  return contacts
    .filter((c) => !c.syncedToMyScouting)
    .slice()
    .sort((a, b) => {
      const dateCmp = (a.contactDate || '').localeCompare(b.contactDate || '');
      if (dateCmp !== 0) return dateCmp;
      return (a.createdAt || '').localeCompare(b.createdAt || '');
    });
}

// ============================================================================
// WAVE 1 ITEM 7: SELECTIVE SINGLE-UNIT / SINGLE-ORG CLEAR
// ============================================================================

export type SelectiveClearTarget =
  | { kind: 'unit'; unitId: string; includeContacts: boolean }
  | { kind: 'frontier-rt' }
  | { kind: 'troop-377' }
  | { kind: 'troop-campaign'; campaignId: string };

export function resetSingleFrontierUnitToBlank(
  unit: FrontierUnit,
  nowIso: string
): FrontierUnit {
  return {
    ...unit,
    charteredOrg: '',
    meetingNight: '',
    meetingLocation: '',
    meetingAddress: '',
    corName: '',
    lastCorCheckIn: '',
    charterExpiresOn: '',
    youthMemberCount: 0,
    calendarShared: false,
    budgetPlanReady: false,
    unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
    unitMetricsHistory: [],
    healthHistory: [],
    confidentialCoachingNote: '',
    leaders: [],
    updatedAt: nowIso,
  };
}

export function applySelectiveSectionClear(
  state: FieldhouseState,
  target: SelectiveClearTarget
): {
  nextState: FieldhouseState;
  purgedContactIds: string[];
  summary: string;
} {
  const nowIso = new Date().toISOString();
  const w1 = resolveWave1Onboarding(state);

  if (target.kind === 'unit') {
    const unit = state.units.find((u) => u.id === target.unitId);
    const unitLabel = unit?.name || target.unitId;
    const purgedContactIds = target.includeContacts
      ? state.contacts.filter((c) => c.unitId === target.unitId).map((c) => c.id)
      : [];

    const nextUnits = state.units.map((u) =>
      u.id === target.unitId ? resetSingleFrontierUnitToBlank(u, nowIso) : u
    );

    const nextContacts = target.includeContacts
      ? state.contacts.filter((c) => c.unitId !== target.unitId)
      : state.contacts;

    const nextAol = state.aolCrossover
      ? {
          ...state.aolCrossover,
          packs: state.aolCrossover.packs.map((p) =>
            p.unitId === target.unitId
              ? {
                  ...p,
                  aolDenCount: 0,
                  troopVisitCompleted: false,
                  crossoverDateLabel: '',
                  bridgedCount: 0,
                  targetTroopsNote: '',
                }
              : p
          ),
        }
      : state.aolCrossover;

    const nextV370 = state.fieldOpsV370
      ? {
          ...state.fieldOpsV370,
          cutoverChecksByUnit: {
            ...state.fieldOpsV370.cutoverChecksByUnit,
            [target.unitId]: {
              graceRosterCleared: false,
              key3YptVerified: false,
              gtss2027Shared: false,
              gtaGrandfatheringBriefed: false,
            },
          },
        }
      : state.fieldOpsV370;

    const nextV400 = state.platformV400
      ? {
          ...state.platformV400,
          unitServicePlanGoals: (state.platformV400.unitServicePlanGoals || []).filter(
            (g) => g.unitId !== target.unitId
          ),
        }
      : state.platformV400;

    const nextV430 = state.fieldOpsV430
      ? {
          ...state.fieldOpsV430,
          corTriageByUnit: {
            ...state.fieldOpsV430.corTriageByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              corSignoffReady: false,
              key3ActiveAndSafeguardingCurrent: false,
              councilSyncExceptionsCount: 0,
              charterAgreementDate: '',
              feb2028CycleBriefed: false,
            },
          },
        }
      : state.fieldOpsV430;

    const nextWave5Unit = state.wave5Operations
      ? {
          ...state.wave5Operations,
          unitPlansByUnit: {
            ...state.wave5Operations.unitPlansByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              successionStatus: 'Unset' as const,
              apprenticeRoleNote: '',
              iolsOrBalooTargetCount: 0,
              renewalBillingMode: 'Unset' as const,
              annualBudgetAdopted: false,
              feb2028CommonCycleReady: false,
              annualDuesNote: '',
            },
          },
        }
      : state.wave5Operations;

    const nextWave6Unit = state.wave6Operations
      ? {
          ...state.wave6Operations,
          unitRecruitmentAndOutdoorByUnit: {
            ...state.wave6Operations.unitRecruitmentAndOutdoorByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              joinNightDate: '',
              beAScoutPinVerified: false,
              onlineAppsReviewedCurrent: false,
              newFamilyWelcomeChairNote: '',
              targetNewYouthGoal: 0,
              outdoorRhythmStatus: 'Unset' as const,
              summerOrDayCampBooked: false,
              annualCalendarShared: false,
              superActivityDestinationNote: '',
            },
          },
        }
      : state.wave6Operations;

    const nextWave7Unit = state.wave7Operations
      ? {
          ...state.wave7Operations,
          unitAdvancementAndCharterByUnit: {
            ...state.wave7Operations.unitAdvancementAndCharterByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              scoutbookPlusSynced: false,
              recognitionCadenceStatus: 'Unset' as const,
              nextCelebrationDate: '',
              advancementChairAdult: '',
              youthLeadershipOrDenChiefActive: false,
              annualReportPresentedToCharter: false,
              facilityWalkthroughVerified: false,
              serviceOrScoutSundayDate: '',
              charterPartnerGratitudeNote: '',
            },
          },
        }
      : state.wave7Operations;

    const nextWave8Unit = state.wave8Operations
      ? {
          ...state.wave8Operations,
          unitRetentionByUnit: {
            ...state.wave8Operations.unitRetentionByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              familyPulseCheckCompleted: false,
              inactiveOutreachCadence: 'Unset' as const,
              familiesNeedingFollowUpCount: 0,
              retentionLeadAdult: '',
              programHighlightHookNote: '',
            },
          },
        }
      : state.wave8Operations;

    const nextWave9Unit = state.wave9Operations
      ? {
          ...state.wave9Operations,
          unitTrainingAndCadenceByUnit: {
            ...state.wave9Operations.unitTrainingAndCadenceByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              directContactLeadersCount: 0,
              positionTrainedLeadersCount: 0,
              allAdultsSafeguardingCurrent: false,
              unitTrainingChairAdult: '',
              nextTrainingTargetNote: '',
              q1AssessmentLogged: false,
              q2SummerProgramCheck: false,
              q3FallJoinBudgetCheck: false,
              q4RenewalKey3Check: false,
            },
          },
        }
      : state.wave9Operations;

    const nextWave10Unit = state.wave10Operations
      ? {
          ...state.wave10Operations,
          unitAnnualCapstoneByUnit: {
            ...state.wave10Operations.unitAnnualCapstoneByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              annualPlanningConferenceHeld: false,
              twelveMonthCalendarPublished: false,
              unitSelfAssessmentReviewed: false,
              topCapstoneStrengthNote: '',
              nextYearPriorityFocusNote: '',
            },
          },
        }
      : state.wave10Operations;

    const nextS2W1Unit = state.season2Wave1Operations
      ? {
          ...state.season2Wave1Operations,
          visitScratchpad:
            state.season2Wave1Operations.visitScratchpad.activeUnitId ===
            target.unitId
              ? {
                  activeUnitId: target.unitId,
                  visitDate: '',
                  contactFormat: 'In-Person Visit' as const,
                  leadersPresentNote: '',
                  quickStrengthsJot: '',
                  quickGoalsJot: '',
                  nextFollowUpJot: '',
                  nextFollowUpDueDate: '',
                }
              : state.season2Wave1Operations.visitScratchpad,
          meetingObservationsByUnit: {
            ...state.season2Wave1Operations.meetingObservationsByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              lastObservedDate: '',
              youthLedOpeningAndFlags: false,
              denOrPatrolBreakoutActive: false,
              handsOnGameOrSkillChallenge: false,
              pacingAndClosingMinuteOnTime: false,
              positiveHighlightNote: '',
            },
          },
        }
      : state.season2Wave1Operations;

    const nextS2W2Unit = state.season2Wave2Operations
      ? {
          ...state.season2Wave2Operations,
          unitSeasonalForecastByUnit: {
            ...state.season2Wave2Operations.unitSeasonalForecastByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              seasonalPriorityFocus: '',
              targetNextVisitMonth: '',
              plannedAdditionalContacts90d: 0,
              feb2028CommonCycleAligned: false,
            },
          },
        }
      : state.season2Wave2Operations;

    const nextS2W3Unit = state.season2Wave3Operations
      ? {
          ...state.season2Wave3Operations,
          unitProgramCoachingByUnit: {
            ...state.season2Wave3Operations.unitProgramCoachingByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              activeDensOrPatrolsCount: 0,
              balooOrIolsTrainedAdultsCount: 0,
              pinewoodOrShakedownPlanned: false,
              blueAndGoldOrCrossoverPlanned: false,
              summertimeOutdoorTrackReady: false,
              programCoachingHighlightNote: '',
            },
          },
          packAolRetentionByPack: state.season2Wave3Operations
            .packAolRetentionByPack[target.unitId]
            ? {
                ...state.season2Wave3Operations.packAolRetentionByPack,
                [target.unitId]: {
                  unitId: target.unitId,
                  graduatingAolCount: 0,
                  committedToTroopCount: 0,
                  undecidedFamiliesCount: 0,
                  troopCampoutOrMeetingVisited: false,
                  myScoutingTransferWalkthroughDone: false,
                  targetTroopCodesNote: '',
                },
              }
            : state.season2Wave3Operations.packAolRetentionByPack,
        }
      : state.season2Wave3Operations;

    const nextS2W4Unit = state.season2Wave4Operations
      ? {
          ...state.season2Wave4Operations,
          unitOutdoorReadinessByUnit: {
            ...state.season2Wave4Operations.unitOutdoorReadinessByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              registeredForNextDistrictEvent: false,
              sledsOrPatrolsEnteredCount: 0,
              coldOrWetWeatherShakedownDone: false,
              twoDeepOutdoorAdultsConfirmed: false,
              outdoorCoachingNote: '',
            },
          },
        }
      : state.season2Wave4Operations;

    const nextS2W6Unit = state.season2Wave6Operations
      ? {
          ...state.season2Wave6Operations,
          charterAndVisibilityByUnit: {
            ...state.season2Wave6Operations.charterAndVisibilityByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              institutionalHeadName: '',
              corContactVerified: false,
              charterAgreementSignedDate: '',
              executiveVisitCompleted: false,
              primaryKeyholderAdult: '',
              backupKeyholderAdult: '',
              postMeetingRoomResetStandard: false,
              annualFacilityWalkthroughDone: false,
              beAScoutPinCoordinatesVerified: false,
              leadResponseOwnerAdult: '',
              googleMapsAndBulletinListed: false,
              localSocialVisibilityActive: false,
            },
          },
        }
      : state.season2Wave6Operations;

    const nextS2W7Unit = state.season2Wave7Operations
      ? {
          ...state.season2Wave7Operations,
          unitSummerCampByUnit: {
            ...state.season2Wave7Operations.unitSummerCampByUnit,
            [target.unitId]: {
              unitId: target.unitId,
              campDestination: '',
              campWeekDates: '',
              estimatedYouthCount: 0,
              depositSubmitted: false,
              campLeaderAdult: '',
              campershipsReviewed: false,
            },
          },
        }
      : state.season2Wave7Operations;

    const nextS2W11Unit =
      state.season2Wave11Operations &&
      (target.unitId === 'troop-358' || target.unitId === 'troop-585')
        ? {
            ...state.season2Wave11Operations,
            troopPatrolCoachingByTroop: {
              ...state.season2Wave11Operations.troopPatrolCoachingByTroop,
              [target.unitId]: {
                unitId: target.unitId,
                plcYouthLedScore: 0,
                monthlyPlcHeldWithWrittenAgenda: false,
                annualYouthPlanningConferenceLedBySpl: false,
                nextYouthElectionDate: '',
                ilstDeliveredWithin45Days: false,
                trainedYouthLeadersCount: 0,
                activePatrolsCount: 0,
                patrolsWithFlagsAndYellsCount: 0,
                patrolMenuAndCampcraftAutonomyVerified: false,
                coachingObservationNote: '',
              },
            },
          }
        : state.season2Wave11Operations;

    const nextS2W12Unit =
      state.season2Wave12Operations && target.unitId.startsWith('pack-')
        ? {
            ...state.season2Wave12Operations,
            packDenActivationByPack: {
              ...state.season2Wave12Operations.packDenActivationByPack,
              [target.unitId]: {
                unitId: target.unitId,
                newDenLeadersOnboardingCount: 0,
                safeguardingAndDenLeaderTraining30dDone: false,
                denLeaderResourcesAndFirstTwoMeetingsReady: false,
                lionFamiliesCount: 0,
                tigerFamiliesCount: 0,
                sharedAdventureHostRotationPublished: false,
                pinewoodWeighInMicroLead: '',
                snackCoordinatorMicroLead: '',
                blueAndGoldDecorMicroLead: '',
                campfireSongMicroLead: '',
                denChiefsRequestedCount: 0,
                denChiefsTrainedAndPairedCount: 0,
                partnerTroopCode: '',
              },
            },
          }
        : state.season2Wave12Operations;

    return {
      nextState: {
        ...state,
        units: nextUnits,
        contacts: nextContacts,
        aolCrossover: nextAol,
        fieldOpsV370: nextV370,
        platformV400: nextV400,
        fieldOpsV430: nextV430,
        wave5Operations: nextWave5Unit,
        wave6Operations: nextWave6Unit,
        wave7Operations: nextWave7Unit,
        wave8Operations: nextWave8Unit,
        wave9Operations: nextWave9Unit,
        wave10Operations: nextWave10Unit,
        season2Wave1Operations: nextS2W1Unit,
        season2Wave2Operations: nextS2W2Unit,
        season2Wave3Operations: nextS2W3Unit,
        season2Wave4Operations: nextS2W4Unit,
        season2Wave6Operations: nextS2W6Unit,
        season2Wave7Operations: nextS2W7Unit,
        season2Wave11Operations: nextS2W11Unit,
        season2Wave12Operations: nextS2W12Unit,
        wave1Onboarding: {
          ...w1,
          deletedContactIds: Array.from(new Set([...w1.deletedContactIds, ...purgedContactIds])),
        },
        updatedAt: nowIso,
      },
      purgedContactIds,
      summary: target.includeContacts
        ? `Cleared ${unitLabel} (metrics, roster, notes & ${purgedContactIds.length} contact log${purgedContactIds.length === 1 ? '' : 's'})`
        : `Cleared ${unitLabel} (metrics, roster & notes — kept contact logs)`,
    };
  }

  if (target.kind === 'frontier-rt') {
    return {
      nextState: {
        ...state,
        roundtable: {
          nextMeetingDate: '',
          location: DEFAULT_ROUNDTABLE_LOCATION,
          commissionerStaffAgenda: [],
          commissionerPrivateNotes: '',
          roundtableOpeningAgenda: [],
          workshopMonthTheme: '',
          workshopAudience: 'All Frontier Leaders',
          workshopBreakoutTopic: '',
          workshopTakeaways: '',
          workshopChecklist: [],
        },
        districtActivities: [],
        milestones: state.milestones.filter((m) => m.category !== 'Roundtable'),
        districtOpsV410: state.districtOpsV410
          ? {
              ...state.districtOpsV410,
              rtPresentUnitCodes: [],
              spotlightUnitCode: '',
              spotlightWinNote: '',
              rtPresenterPipeline: [],
            }
          : state.districtOpsV410,
        fieldOpsV430: state.fieldOpsV430
          ? {
              ...state.fieldOpsV430,
              rtTopicPollOptions: [],
            }
          : state.fieldOpsV430,
        wave5Operations: state.wave5Operations
          ? {
              ...state.wave5Operations,
              rtHandoutResourceLinksNote: '',
              rtDistrictAnnouncementsNote: '',
              districtEventStaffRoster: [],
            }
          : state.wave5Operations,
        wave6Operations: state.wave6Operations
          ? {
              ...state.wave6Operations,
              rtBreakoutRunOfShow: {
                openingHook3Min: '',
                coreDemo12Min: '',
                unitTakeaway5Min: '',
                cubFacilitatorAdult: '',
                troopFacilitatorAdult: '',
                avAndHandoutsReady: false,
              },
              districtEventContingency: {
                hostPermitConfirmed: false,
                firstAidAndWarmingStocked: false,
                weatherPosture: 'Green — Full Outdoor',
                parkingAndTrailerNote: '',
                nearestUrgentCareNote: '',
                campmasterOrFacilityContact: '',
              },
            }
          : state.wave6Operations,
        wave7Operations: state.wave7Operations
          ? {
              ...state.wave7Operations,
              dcHuddleActions: [],
              dcCouncilSyncWinsNote: '',
              dcCalendarHeadsUpNote: '',
              districtEventAfterAction: {
                eventTitle: '',
                participatingPatrolsOrDensCount: 0,
                registeredAdultVolunteersCount: 0,
                whatWorkedBestNote: '',
                fixForNextYearNote: '',
                gearAndConsumablesRestockNote: '',
                thankYouNotesSent: false,
              },
            }
          : state.wave7Operations,
        wave8Operations: state.wave8Operations
          ? {
              ...state.wave8Operations,
              rtGuestSpeakers: [],
              rtChurchKeySetupLeadAdult: '',
              rtCoffeeHospitalityReady: false,
              districtEventBudgetAndPatches: {
                eventTitle: '',
                patchesOrderedCount: 0,
                patchesOnHandCount: 0,
                ribbonsAndAwardsReady: false,
                estimatedParticipantsCount: 0,
                perParticipantFeeDollars: 0,
                estimatedSiteAndSupplyCostDollars: 0,
                councilAccountCodeOrNote: '',
                budgetSubmittedToDe: false,
              },
            }
          : state.wave8Operations,
        wave9Operations: state.wave9Operations
          ? {
              ...state.wave9Operations,
              frontier44Triage: {
                priorityUnitCodes: [],
                openCommissionerRecruitsCount: 0,
                districtMembershipRallyNote: '',
                nextDistrictKey3BriefNote: '',
              },
              districtEventCommsAndGate: {
                checkInTableOpenTime: '',
                primaryFrsGmrsChannelNote: '',
                cellDeadZoneBackupNote: '',
                unitsCheckedInCount: 0,
                unitsCheckedOutCleanCount: 0,
                lostPersonProtocolBriefedToStaff: false,
                gateRegistrarAdult: '',
              },
            }
          : state.wave9Operations,
        wave10Operations: state.wave10Operations
          ? {
              ...state.wave10Operations,
              rtAnnualThemes: [],
              rtAnnualCalendarPublishedToUnits: false,
              districtEventGearLocker: {
                pinewoodTrackAndTimerStatusNote: '',
                klondikeSignsAndPolesStoredClean: false,
                firstAidManikinsAndKitsRestocked: false,
                perpetualTrophiesEngravedAndReady: false,
                storageCustodianAdult: '',
                storageLocationNote: '',
              },
            }
          : state.wave10Operations,
        season2Wave1Operations: state.season2Wave1Operations
          ? {
              ...state.season2Wave1Operations,
              rtMonthlyAttendanceHistory: [],
            }
          : state.season2Wave1Operations,
        season2Wave2Operations: state.season2Wave2Operations
          ? {
              ...state.season2Wave2Operations,
              districtMomentumTargets: {
                springRecruitingPacksTargetCount: 0,
                summerCampTroopsTargetCount: 0,
                targetRtTurnoutUnitsCount: 0,
                seasonalDistrictFocusNote: '',
              },
              districtEventCapacityForecast: {
                eventTitle: '',
                priorYearYouthCount: 0,
                priorYearPatrolsOrDensCount: 0,
                expectedGrowthPct: 0,
                targetPatrolsPerStation: 2,
              },
            }
          : state.season2Wave2Operations,
        season2Wave3Operations: state.season2Wave3Operations
          ? {
              ...state.season2Wave3Operations,
              rtCubBreakoutClinic: {
                featuredRankOrAdventureFocus: '',
                cubBreakoutFacilitatorAdult: '',
                handsOnPropOrCraftReady: false,
                balooAndDayCampDatesAnnounced: false,
                aolTroopOpenHouseFlyerShared: false,
                takeHomeLeaderTipNote: '',
              },
              districtCubFamilyEvent: {
                cubEventTitle: '',
                eventDate: '',
                registeredCubPacksCount: 0,
                estimatedCubYouthCount: 0,
                balooOrRangeCertVerified: false,
                scaleTrackOrGearTested: false,
                familyWelcomeAndJoinTableReady: false,
              },
            }
          : state.season2Wave3Operations,
        season2Wave4Operations: state.season2Wave4Operations
          ? {
              ...state.season2Wave4Operations,
              klondikeSledInspection: {
                eventTitle: '',
                sledsInspectedCount: 0,
                sledsPassedFullGearCount: 0,
                tenEssentialsVerified: false,
                sledBrakeAndTowRopeSafe: false,
                patrolFirstAidAndBlanketVerified: false,
                drySocksAndSpareGlovesVerified: false,
                chiefInspectorAdult: '',
                inspectionHighlightsNote: '',
              },
              coldWeatherSafety: {
                hasWeatherReading: false,
                ambientTempF: 32,
                windMph: 10,
                warmingStationsActiveCount: 0,
                hotBrothHydrationReady: false,
                buddyCheckIntervalMinutes: 0,
                warmingStationLeadAdult: '',
                coldWeatherAdvisoryNote: '',
              },
              offlineRadioRelay: {
                venuePresetId: 'hmsr',
                primaryCommandChannelNote: '',
                medicalSafetyChannelNote: '',
                parkingGateChannelNote: '',
                knownCellDeadZonesNote: '',
                scheduledRadioCheckTimesNote: '',
                netControlAdult: '',
              },
              rtOutdoorPromoTracker: {
                featuredOutdoorEventTitle: '',
                earlyBirdCutoffDate: '',
                registeredFrontierPacksCount: 0,
                registeredFrontierTroopsCount: 0,
                promoDisplayAndLeaderGuideAtRt: false,
                outdoorPromoLeadAdult: '',
              },
            }
          : state.season2Wave4Operations,
        season2Wave5Operations: state.season2Wave5Operations
          ? {
              ...state.season2Wave5Operations,
              pinnedPriorities: state.season2Wave5Operations.pinnedPriorities.filter(
                (p) => p.roleScope !== 'roundtable'
              ),
            }
          : state.season2Wave5Operations,
        season2Wave6Operations: state.season2Wave6Operations
          ? {
              ...state.season2Wave6Operations,
              districtFlyerChannels: state.season2Wave6Operations.districtFlyerChannels.map(
                (ch) => ({
                  ...ch,
                  eflyerApproved: false,
                  flyersDistributed: false,
                  civicBoardPosted: false,
                  leadVolunteer: '',
                  updatedAt: nowIso,
                })
              ),
            }
          : state.season2Wave6Operations,
        season2Wave8Operations: state.season2Wave8Operations
          ? {
              ...state.season2Wave8Operations,
              peerUcAssignedUnitCodes: [],
              districtMeritNomination: {
                nomineeAdultName: '',
                nomineeRoleAndUnitCode: '',
                scoutingTenureYears: 0,
                noteworthyDistrictServiceNote: '',
                communityServiceNote: '',
                secondingEndorsementsReady: false,
              },
            }
          : state.season2Wave8Operations,
        season2Wave11Operations: state.season2Wave11Operations
          ? {
              ...state.season2Wave11Operations,
              rtScoutsBsaPlcClinic: {
                clinicFocusTopic: '',
                facilitatorAdult: '',
                plcAgendaTemplateHandoutReady: false,
                ilstQuickStartGuideReady: false,
                olderScoutHighAdventureRetentionHookReady: false,
                clinicTakeawayNote: '',
              },
            }
          : state.season2Wave11Operations,
        season2Wave12Operations: state.season2Wave12Operations
          ? {
              ...state.season2Wave12Operations,
              rtNewCubLeaderHuddle: {
                huddleHostAdult: '',
                firstTimeCubLeadersWelcomedCount: 0,
                bobcatAndAdventureLoopDemoReady: false,
                twoDeepAndLionTigerPartnerBriefed: false,
                buddyCommissionerPaired: false,
                welcomeScriptCustomNote: '',
              },
            }
          : state.season2Wave12Operations,
        season2Wave13Operations: undefined,
        updatedAt: nowIso,
      },
      purgedContactIds: [],
      summary: 'Cleared Frontier District Roundtable & District Activities (6 Units & Troop 377 untouched)',
    };
  }

  if (target.kind === 'troop-377') {
    return {
      nextState: {
        ...state,
        troopCampaigns: [],
        milestones: state.milestones.filter((m) => m.category !== 'Troop 377'),
        hmsrCamp: {
          campDatesLabel: '',
          campsiteName: '',
          meritBadgePrepNotes: '',
          depositMilestones: [],
          adultCoverageRoster: [],
          youthAttendingCount: 0,
          youthPartsABCount: 0,
          youthPartCPhysicalCount: 0,
          adultsAttendingCount: 0,
          adultsPartsABCCount: 0,
        },
        outingCalculator: {
          outingName: '',
          isOvernight: true,
          youthCount: 0,
          femaleYouthAttending: false,
          registered21PlusLeaders: 0,
          registeredFemale21PlusLeaders: 0,
          additionalAdultDrivers: 0,
          vehicles: [],
        },
        fieldOpsV430: state.fieldOpsV430
          ? {
              ...state.fieldOpsV430,
              deliveryDayBays: [],
              masterTruckVerified: false,
              glazeStagingStartedEpochMs: null,
              deliveryVarianceSummary: '',
            }
          : state.fieldOpsV430,
        wave5Operations: state.wave5Operations
          ? {
              ...state.wave5Operations,
              fundraiserSettlement: {
                glazedSellPrice: 0,
                glazedWholesaleCost: 0,
                assortedSellPrice: 0,
                assortedWholesaleCost: 0,
                coffeeSellPrice: 0,
                coffeeWholesaleCost: 0,
                supplyAndDeliveryExpense: 0,
                vendorInvoicePaid: false,
                treasurerDepositVerified: false,
                settlementNote: '',
              },
              postOutingGearTriage: {
                wetTentsDryingCount: 0,
                stoveOrLanternRepairCount: 0,
                consumablesRestockNote: '',
                assignedQmPatrolNote: '',
                allBinsReturnedVerified: false,
              },
            }
          : state.wave5Operations,
        wave6Operations: state.wave6Operations
          ? {
              ...state.wave6Operations,
              troop377Hospitality: {
                eventTitle: '',
                eventDate: '',
                venueSetupNote: '',
                hospitalityLead: 'Chad Geist',
                expectedGuestsCount: 0,
                ceremonyScriptReady: false,
                hallSetupVerified: false,
              },
              troop377NewScoutOnboarding: {
                incomingFirstYearCount: 0,
                parentOrientationHeld: false,
                patrolAndHandbookAssignedCount: 0,
                shakeoutCampoutCompletedCount: 0,
                hmsrFirstYearProgramNote: '',
                troopGuideAsmMentor: '',
              },
            }
          : state.wave6Operations,
        wave7Operations: state.wave7Operations
          ? {
              ...state.wave7Operations,
              troop377ServiceProjects: [],
              troop377CommissarySafety: {
                activePatrolMenusCount: 0,
                menusAndDutyRostersVerifiedCount: 0,
                allergyAndDietaryControlsConfirmed: false,
                adultLiquidFuelSupervisionVerified: false,
                bearBagOrCritterLockConfirmed: false,
                waterAndFuelReservesNote: '',
                grubmasterAdultAdvisor: '',
              },
            }
          : state.wave7Operations,
        wave8Operations: state.wave8Operations
          ? {
              ...state.wave8Operations,
              troop377BoothChecklist: {
                venueLocationLabel: '',
                twoDeepAdultCashCustodiansConfirmed: false,
                councilMoneyEarningPermitOnHand: false,
                changeBankStartingDollars: 0,
                digitalQrPaymentTested: false,
                youthCourtesyAndSafetyBriefed: false,
                boothShiftLeadAdult: 'Chad Geist',
              },
              troop377HmsrSwimAndDietary: {
                preCampSwimChecksCompletedCount: 0,
                preCampSwimTestDate: '',
                diningHallDietaryFormsSubmittedCount: 0,
                campershipApplicationsSubmitted: false,
                tradingPostAndFeeGuidanceShared: false,
                swimCheckCoordinatorAdult: '',
              },
            }
          : state.wave8Operations,
        wave9Operations: state.wave9Operations
          ? {
              ...state.wave9Operations,
              troop377TrailerSafety: {
                paInspectionExpirationMonth: '',
                registrationAndPlateCurrent: false,
                tiresBearingsAndSpareVerified: false,
                lightsBreakawayAndChainsChecked: false,
                fireExtinguisherAndFirstAidInTrailer: false,
                approvedTowDriversNote: '',
                trailerStorageLocationNote: '',
              },
              troop377EagleSupport: {
                activeEagleWorkdaysCount: 0,
                committeeProposalReviewsCount: 0,
                fundraisingAppRulesBriefed: false,
                toolSafetyAdultSupervisorAssigned: false,
                beneficiarySignoffReminderShared: false,
                eagleAdvisorAdultLead: 'Chad Geist',
              },
            }
          : state.wave9Operations,
        wave10Operations: state.wave10Operations
          ? {
              ...state.wave10Operations,
              troop377CourtOfHonor: {
                courtOfHonorDate: '',
                advancementReportAndCardsPurchased: false,
                youthEmceeAndFlagTeamRehearsed: false,
                refreshmentsAndProgramPrinted: false,
                rankAndAwardPresentationsCount: 0,
                eventChairAdult: 'Chad Geist',
              },
              troop377HealthBinder: {
                activeYouthFormsCurrentCount: 0,
                activeAdultFormsCurrentCount: 0,
                formsExpiringWithin60DaysCount: 0,
                lockedPrivacyBinderVerified: false,
                campoutFirstAidKitAndEpiCheck: false,
                medicalRecordsCoordinatorAdult: '',
              },
            }
          : state.wave10Operations,
        season2Wave1Operations: state.season2Wave1Operations
          ? {
              ...state.season2Wave1Operations,
              troop377ParentInfoSheet: {
                departureMeetTimeAndSpot: '',
                returnEstimateTimeAndSpot: '',
                venueAddressAnd911Note: '',
                perScoutFeeDollars: 0,
                feeDueDate: '',
                emergencyAdultContactNote: '',
                gearHighlightNote: '',
                ahmrAndPermissionReminderIncluded: true,
              },
            }
          : state.season2Wave1Operations,
        season2Wave2Operations: state.season2Wave2Operations
          ? {
              ...state.season2Wave2Operations,
              troop377SeasonalRunway: {
                activeYouthRosterCount: 0,
                projectedOutingTurnoutPct: 0,
                plannedCampoutsNext6Months: 0,
                estimatedSubsidyPerScoutPerCampoutDollars: 0,
                targetSummerCampReserveDollars: 0,
                currentEventReserveDollars: 0,
                treasurerRunwayNote: '',
              },
            }
          : state.season2Wave2Operations,
        season2Wave3Operations: state.season2Wave3Operations
          ? {
              ...state.season2Wave3Operations,
              troop377AolOpenHouse: {
                openHouseDate: '',
                invitedPackCodesNote: '',
                expectedVisitingAolCount: 0,
                youthTroopGuidesAndSplAssigned: false,
                handsOnSkillStationReady: false,
                parentQaAndGearDisplayReady: false,
                hostLeadAdult: 'Chad Geist',
              },
            }
          : state.season2Wave3Operations,
        season2Wave4Operations: state.season2Wave4Operations
          ? {
              ...state.season2Wave4Operations,
              troop377CampsiteDuty: {
                campsiteOrCabinName: '',
                activePatrolsCount: 0,
                youthTentsCount: 0,
                adultSoloTentsCount: 0,
                waterAndWoodPatrolNote: '',
                cookAndCleanKpPatrolNote: '',
                bearBagAndSumpVerified: false,
                separateAdultYouthTentingVerified: false,
                twoYearAgeGapYouthTentingVerified: false,
                campsiteLeadAdult: 'Chad Geist',
              },
            }
          : state.season2Wave4Operations,
        season2Wave5Operations: state.season2Wave5Operations
          ? {
              ...state.season2Wave5Operations,
              pinnedPriorities: state.season2Wave5Operations.pinnedPriorities.filter(
                (p) => p.roleScope !== 'troop377'
              ),
            }
          : state.season2Wave5Operations,
        season2Wave6Operations: state.season2Wave6Operations
          ? {
              ...state.season2Wave6Operations,
              troop377ScoutSundayPlan: {
                eventMode: 'Scout Sunday / Sabbath',
                eventDate: '',
                youthColorGuardAndGreetersCount: 0,
                youthImpactReportReady: false,
                pastorOrIhRecognitionReady: false,
                coordinatorAdult: 'Chad Geist',
                programNotes: '',
              },
            }
          : state.season2Wave6Operations,
        season2Wave7Operations: state.season2Wave7Operations
          ? {
              ...state.season2Wave7Operations,
              hmsrDailyCheckIns: {},
              hmsrAdultRotationShifts: [],
              hmsrMedicalAndHeatAudit: {
                femaleYouthOvernightAttending: false,
                sundayMedicalRecheckCount: 0,
                doubleLockedMedBoxVerified: false,
                dailyHydrationAndHeatIndexChecked: false,
                buddyBoardAndSiteFirstAidVerified: false,
                trailblazerFirstYearCount: 0,
                trailblazerMentorAdult: '',
                olderHighAdventureCount: 0,
                highAdventureMentorAdult: '',
                afternoonPatrolProjectNote: '',
              },
            }
          : state.season2Wave7Operations,
        season2Wave8Operations: state.season2Wave8Operations
          ? {
              ...state.season2Wave8Operations,
              troop377AdultRecognitionRoster:
                state.season2Wave8Operations.troop377AdultRecognitionRoster.map((r) => ({
                  ...r,
                  safeguardingCurrent: false,
                  positionSpecificTrained: false,
                  iolsOutdoorTrained: false,
                  woodBadgeOrKnotEligible: false,
                  updatedAt: nowIso,
                })),
            }
          : state.season2Wave8Operations,
        season2Wave11Operations: state.season2Wave11Operations
          ? {
              ...state.season2Wave11Operations,
              troopPatrolCoachingByTroop: {
                ...state.season2Wave11Operations.troopPatrolCoachingByTroop,
                'troop-377': {
                  unitId: 'troop-377',
                  plcYouthLedScore: 0,
                  monthlyPlcHeldWithWrittenAgenda: false,
                  annualYouthPlanningConferenceLedBySpl: false,
                  nextYouthElectionDate: '',
                  ilstDeliveredWithin45Days: false,
                  trainedYouthLeadersCount: 0,
                  activePatrolsCount: 0,
                  patrolsWithFlagsAndYellsCount: 0,
                  patrolMenuAndCampcraftAutonomyVerified: false,
                  coachingObservationNote: '',
                },
              },
              troop377AsmCoachingMatrix:
                state.season2Wave11Operations.troop377AsmCoachingMatrix.map((a) => ({
                  ...a,
                  mentoredYouthPorOrPatrolArea: '',
                  nextScoutmasterMinuteDate: '',
                  minuteThemeNote: '',
                  updatedAt: nowIso,
                })),
            }
          : state.season2Wave11Operations,
        season2Wave14Operations: undefined,
        updatedAt: nowIso,
      },
      purgedContactIds: [],
      summary: 'Cleared Troop 377 campaigns, HMSR camp & outing data (6 Units & Frontier RT untouched)',
    };
  }

  // Single Troop 377 campaign removal
  const removed = state.troopCampaigns.find((c) => c.id === target.campaignId);
  return {
    nextState: {
      ...state,
      troopCampaigns: state.troopCampaigns.filter((c) => c.id !== target.campaignId),
      updatedAt: nowIso,
    },
    purgedContactIds: [],
    summary: `Removed Troop 377 campaign "${removed?.title || target.campaignId}"`,
  };
}
