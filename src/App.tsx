import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  BookOpen,
  Cloud,
  Compass,
  FileText,
  Flame,
  QrCode,
  RotateCcw,
  Settings,
  Tent,
  WifiOff,
} from 'lucide-react';
import { onAuthStateChanged, signInWithPopup, signOut, User } from 'firebase/auth';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  onSnapshot,
  query,
  setDoc,
  Unsubscribe,
  where,
} from 'firebase/firestore';
import {
  auth,
  db,
  googleProvider,
  handleFirestoreError,
  OperationType,
} from './firebase';
import { clearAccessToken } from './services/googleAuth';
import { GmailCalendarSyncModal } from './components/GmailCalendarSyncModal';
import {
  GuidedUnitSetupModal,
  SelectiveSectionClearModal,
  UnsyncedMyScoutingQueueModal,
} from './components/Wave1OnboardingModals';
import {
  applySelectiveSectionClear,
  resolveWave1Onboarding,
  SelectiveClearTarget,
  upsertTrustedLeaderSender,
} from './utils/wave1OnboardingSuite';
import { createInitialSeedState } from './seedData';
import {
  DistrictMilestone,
  FieldhouseState,
  FieldhouseThemeMode,
  FieldOpsV370State,
  FocusLensId,
  QuartermasterItemStatus,
  StationJudgeEntry,
  TabId,
  UnitContactEntry,
} from './types';
import {
  HeaderMilestones,
  MilestoneAndTonightStrip,
  triggerHaptic,
} from './components/HeaderMilestones';
import { UnitsHubTab } from './components/UnitsHubTab';
import { FrontierRoundtableTab } from './components/FrontierRoundtableTab';
import { Troop377Tab } from './components/Troop377Tab';
import { Policy2027Tab } from './components/Policy2027Tab';
import { ContactLoggerModal, ContactLoggerPrefill } from './components/ContactLoggerModal';
import { SettingsModal } from './components/SettingsModal';
import { QrAndReportModal, QrSheetPayload } from './components/QrAndReportModal';
import { RedMapLanternModal } from './components/FieldSafetyAndLanternModal';
import {
  CommandPaletteModal,
  QrCameraScannerModal,
} from './components/CommandPaletteAndScannerModal';
import { IcsCalendarImportModal } from './components/TrailWeatherAndIcsWidgets';
import { OutingCostAndGrubmasterCard } from './components/FieldhouseV310Widgets';
import { FundraiserCashBoxAndCeremonySuite } from './components/FieldhouseV360Widgets';
import { Feb8FundraiserShiftBoardCard } from './components/FieldhouseV370Widgets';
import { FieldhouseV380DreambeansDeck } from './components/FieldhouseV380DreambeansDeck';
import {
  CrossAppEcosystemBridgeCard,
  DriveHomeVoiceDebriefCard,
  OfflineHmsrTacticalMapCard,
  UnitMomentumForecastCard,
  VisualBriefAndCommitteeSuite,
} from './components/FieldhouseV390FlagshipWidgets';
import {
  CommissionerVaultAndCheckpointsCard,
  MayorHqRaceControlCard,
  MissionModeCockpitCard,
  Policy2027FieldRefereeSuite,
  Troop377OutingAutopilotCard,
  UnitServicePlanBuilderCard,
} from './components/FieldhouseV400PlatformWidgets';
import {
  CommissionerCorpsCoverageAndRelayCard,
  Frontier44UnitMasterDirectoryCard,
  HybridRoundtableProducerCard,
  ScoutQuestAndSpringCommandCard,
  Troop377CrossoverAndEarlyBirdCard,
  VolunteerRecognitionSpotterCard,
} from './components/FieldhouseV410DistrictWidgets';
import {
  DeliveryDayTailgateDispatchCard,
  Interactive2027PolicySimulatorCard,
  Jan1CorCutoverTriageCard,
  OfflineDaylightAlmanacAndEapCard,
  OfflineQrFieldhouseBeamCard,
  RtLiveTopicPollAndIcsCard,
} from './components/FieldhouseV430CommandWidgets';
import {
  ActiveOrgSectionId,
  mapOrgSectionToBottomTab,
  mapTabToDefaultOrgSection,
  PolicyOrgSubSectionId,
  SingleUnitDedicatedWorkspace,
  UcPortfolioSubSectionId,
} from './components/FieldhouseV440OrgWorkspace';
import {
  CollapsibleToolsSection,
  RoleSubTabBar,
} from './components/CollapsibleToolsSection';
import {
  buildMonthlyFrontierReport,
  DEFAULT_COMMISSIONER_RECOGNITION,
} from './utils/coachingAndSchedule';
import {
  DEFAULT_FIELD_SAFETY,
  DEFAULT_QUARTERMASTER_DUTY,
  DEFAULT_STATION_JUDGE,
  resolveActiveProfile,
} from './utils/v220DefaultsAndHelpers';
import {
  LEGACY_DEMO_CONTACT_IDS,
  mergeFieldhouseStates,
  normalizeLegacyBoilerplate,
} from './utils/workspaceMergeAndClean';
import { saveSnapshotToVault } from './utils/v310Helpers';
import { mergeImportedMilestones } from './utils/v340Features';
import { resolveFieldOpsV370 } from './utils/v370FieldSuite';
import {
  createCapturedBeanFromShare,
  resolveDreambeansBridge,
} from './utils/v380DreambeansSuite';
import {
  deleteContactWithTombstoneInState,
  updateExistingContactInState,
} from './utils/wave2CadenceSuite';
import {
  MultiUnitBatchMetricsModal,
  ParkingLotPrepModal,
  Wave2FollowUpAndYptRadarCard,
} from './components/Wave2CadenceModalsAndCards';
import {
  RtRollCallToMyScoutingBridgeCard,
  Wave3AolBridgingAndPairedSynergyCard,
  Wave3CommissionerAwardAuditCard,
  Wave3FrontierEventPasteAndCrudCard,
  Wave3Troop377GtssDepartureGateCard,
  Wave3Troop377ReconciliationAndCrudCard,
} from './components/Wave3OperationsCards';
import {
  Wave4HmsrSummerCampReadinessCard,
  Wave4Jan2027AdvancementRefereeCard,
  Wave4KlondikeLeaderboardAndCertsCard,
  Wave4MilestoneRadarCrudCard,
  Wave4PairedCharterSynergyCard,
  Wave4PostRtRecapAndMissingOutreachCard,
} from './components/Wave4MajorCards';
import {
  Camping2027OvernightMatrixCard,
  DistrictEventStaffSafetyCard,
  Key3SuccessionAndTrainingCard,
  RoundtableTakeHomePacketCard,
  Troop377FundraiserSettlementCard,
  Troop377PostOutingGearTriageCard,
  UnitBudgetAndFeb2028RenewalCard,
} from './components/Wave5FieldCards';
import {
  DistrictEventSiteAndWeatherContingencyCard,
  FiscalAndSafeguarding2027RefereeCard,
  RoundtableBreakoutRunOfShowCard,
  Troop377NewScoutOnboardingCard,
  Troop377SpecialEventHospitalityCard,
  UnitOutdoorCalendarReadinessCard,
  UnitRecruitmentAndBeAScoutCard,
} from './components/Wave6FieldCards';
import {
  CharteredOrgStewardshipCard,
  DcHuddleActionTrackerCard,
  DistrictEventAfterActionPlaybookCard,
  OutdoorHazards2027RefereeCard,
  Troop377CommissaryAndFuelSafetyCard,
  Troop377ServiceAndConservationCard,
  UnitAdvancementAndScoutbookCard,
} from './components/Wave7FieldCards';
import {
  DistrictEventBudgetAndPatchesCard,
  GovernanceAndCeremonies2027RefereeCard,
  RtGuestSpeakerAndHospitalityCard,
  SiblingDenChiefAndGearBridgeCard,
  Troop377HmsrSwimAndDietaryCard,
  Troop377StorefrontBoothCard,
  UnitRetentionAndPulseCard,
} from './components/Wave8FieldCards';
import {
  DistrictEventGateAndCommsCard,
  Frontier44DistrictTriageCard,
  QuarterlyCommissionerCadenceCard,
  TravelAndTrek2027RefereeCard,
  Troop377EagleWorkdaySupportCard,
  Troop377TrailerSafetyCard,
  UnitAdultTrainingAndSafeguardingCard,
} from './components/Wave9FieldCards';
import {
  CommissionerAnnualCapstoneCard,
  DistrictEventGearLockerCard,
  InclusionAndRenewal2027RefereeCard,
  RtAnnualThemeCalendarCard,
  Troop377CourtOfHonorPlannerCard,
  Troop377HealthBinderAuditCard,
  UnitAnnualProgramCapstoneCard,
} from './components/Wave10FieldCards';
import {
  AgeAppropriate2027ActivityMatrixCard,
  Key3AndDistrictOutreachDraftsCard,
  LiveUnitVisitScratchpadCard,
  MeetingNightObservationCard,
  RtSignInPosterAndStreakTrackerCard,
  Troop377ParentInfoSheetCard,
} from './components/Season2Wave1Cards';
import {
  DistrictEventCapacityForecasterCard,
  FrontierDistrictMomentumForecastCard,
  SeasonalVisitCadenceAndFeb2028ForecastCard,
  Transition2027TimelineCalculatorCard,
  Troop377SeasonalRunwayForecasterCard,
  UnitMetricsTrendAndSparklineCard,
} from './components/Season2Wave2Cards';
import {
  CubAndAol2027PolicyRefereeCard,
  CubPackProgramAndBalooCoachingCard,
  DistrictCubFamilyEventPlannerCard,
  PackAolRetentionMatchmakerCard,
  RtCubBreakoutClinicPlannerCard,
  Troop377AolOpenHousePlannerCard,
} from './components/Season2Wave3Cards';
import {
  KlondikeSledAndColdWeatherSafetyCard,
  OfflineRadioAndDeadZoneRelayCard,
  RtOutdoorPromoAndCamporeeRegistrationCard,
  Troop377CampsiteDutyAndTentingCard,
  UnitOutdoorCamporeeReadinessCard,
  WinterCampingAndHeaterBan2027RefereeCard,
} from './components/Season2Wave4Cards';
import {
  GlobalFieldhouseSearchModal,
  SmartCoachingSuggestionEngineCard,
  TonightsMissionCommandBar,
} from './components/Season2Wave5Cards';
import {
  CharterCampAdultDigital2027RefereeCard,
  CharterPartnerAndVisibilityCard,
  DistrictCommissionerCoverageAndAwardsCard,
  DistrictCommunityFlyerMatrixCard,
  OfflineResilienceAndFirewallSuiteCard,
  PeerUcHandoffAndDoctorateCalculatorCard,
  SixUnitSummerAndDayCampTrackerCard,
  Troop377AdultTrainingAndRecognitionCard,
  Troop377CharterAppreciationAndScoutSundayCard,
  Troop377HmsrWeeklongOpsCard,
} from './components/Season2Waves6To9Cards';
import { appendRecentFieldEditLog } from './utils/season2Waves6To9Suite';
import { SeasonalModesAndMultiYearArchiveCard } from './components/Season2Wave10Cards';
import {
  buildAllDrawerHeaderSummaryPills,
  evaluateActiveSeasonalLens,
} from './utils/season2Wave10Suite';
import {
  OleyRtInteractiveBreakoutsAndLibraryCard,
  PackDenLeaderAndLionTigerActivationCard,
  PatrolCubRtFundraising2027RefereeCard,
  Troop377MultiFundraiserAndSponsorStewardshipCard,
  TroopPatrolMethodAndPlcCoachingCard,
} from './components/Season2Waves11To14Cards';
import {
  ChangeCoverGlassPill,
  CoverPhotoPickerModal,
  CoverPhotoPickerTarget,
} from './components/CoverPhotoPickerModal';
import { PhotoStageHero } from './components/ProUiPrimitives';
import { resolveStoredCoverToSrc } from './utils/outdoorPhotoGallery';

const STORAGE_KEY = 'frontier_fieldhouse_state_v1';

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

function loadLocalState(): FieldhouseState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as FieldhouseState;
      if (parsed && Array.isArray(parsed.units) && Array.isArray(parsed.policies)) {
        return normalizeLegacyBoilerplate(parsed);
      }
    }
  } catch {
    // Fall back to pre-seeded defaults
  }
  const seeded = normalizeLegacyBoilerplate(createInitialSeedState());
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(seeded));
  } catch {
    // Ignore private-browsing quota issues
  }
  return seeded;
}

type FrontierDistrictSubViewId = 'rt' | 'events' | 'directory';
type CleanTroopSubViewId = 'safety' | 'fundraisers' | 'hmsr' | 'gear';

export const App: React.FC = () => {
  const [state, setState] = useState<FieldhouseState>(() => loadLocalState());
  const [activeTab, setActiveTabRaw] = useState<TabId>('units');
  const [activeOrg, setActiveOrg] = useState<ActiveOrgSectionId>('uc-portfolio');
  const [scheduleManagerOpen, setScheduleManagerOpen] = useState(false);
  const [ucRollupSection, setUcRollupSection] = useState<UcPortfolioSubSectionId>('overview');
  const [districtSubView, setDistrictSubView] = useState<FrontierDistrictSubViewId>('rt');
  const [troopSubView, setTroopSubView] = useState<CleanTroopSubViewId>('safety');
  const [policyOrgSubSection, setPolicyOrgSubSection] = useState<PolicyOrgSubSectionId>('cards');
  const [selectedUnitId, setSelectedUnitId] = useState<string>('pack-358');

  const setActiveTab = useCallback((nextTab: TabId) => {
    setActiveTabRaw(nextTab);
    setActiveOrg((prevOrg) =>
      mapOrgSectionToBottomTab(prevOrg) === nextTab
        ? prevOrg
        : mapTabToDefaultOrgSection(nextTab)
    );
  }, []);

  const selectPrimaryTab = useCallback((nextTab: TabId) => {
    setActiveTabRaw(nextTab);
    setActiveOrg(mapTabToDefaultOrgSection(nextTab));
  }, []);

  const selectOrgWorkspace = useCallback((nextOrg: ActiveOrgSectionId) => {
    setActiveOrg(nextOrg);
    setActiveTabRaw(mapOrgSectionToBottomTab(nextOrg));
    if (nextOrg === 'district-events') setDistrictSubView('events');
    if (nextOrg === 'district-directory') setDistrictSubView('directory');
    if (nextOrg === 'district-rt') setDistrictSubView('rt');
    if (nextOrg.startsWith('unit:')) {
      setSelectedUnitId(nextOrg.slice(5));
    }
  }, []);
  const [contactModalOpen, setContactModalOpen] = useState(false);
  const [contactTargetUnit, setContactTargetUnit] = useState<string>('pack-358');
  const [contactPrefill, setContactPrefill] = useState<ContactLoggerPrefill | null>(null);
  const [editingContact, setEditingContact] = useState<UnitContactEntry | null>(null);
  const [qrModalPayload, setQrModalPayload] = useState<QrSheetPayload | null>(null);
  const [qrScannerOpen, setQrScannerOpen] = useState(false);
  const [icsImportOpen, setIcsImportOpen] = useState(false);
  const [gmailCalendarSyncOpen, setGmailCalendarSyncOpen] = useState(false);
  const [guidedSetupUnitId, setGuidedSetupUnitId] = useState<string | null>(null);
  const [myScoutingQueueOpen, setMyScoutingQueueOpen] = useState(false);
  const [selectiveClearOpen, setSelectiveClearOpen] = useState(false);
  const [selectiveClearUnitId, setSelectiveClearUnitId] = useState<string | null>(null);
  const [batchMetricsOpen, setBatchMetricsOpen] = useState(false);
  const [parkingLotPrepUnitId, setParkingLotPrepUnitId] = useState<string | null>(null);
  const [lastCloudSyncIso, setLastCloudSyncIso] = useState<string | null>(null);
  const [cloudSyncBusy, setCloudSyncBusy] = useState(false);
  const [commandPaletteOpen, setCommandPaletteOpen] = useState(false);
  const [globalSearchOpen, setGlobalSearchOpen] = useState(false);
  const [redLanternOpen, setRedLanternOpen] = useState(false);
  const [nativeAuthMode, setNativeAuthMode] = useState<boolean>(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [inboxScheduleModalOpen, setInboxScheduleModalOpen] = useState(false);
  const [coverPickerTarget, setCoverPickerTarget] = useState<CoverPhotoPickerTarget | null>(null);
  const [jumpTargetId, setJumpTargetId] = useState<string | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [canUndo, setCanUndo] = useState(false);
  const [undoDepth, setUndoDepth] = useState(0);
  const [isOnline, setIsOnline] = useState<boolean>(
    typeof navigator !== 'undefined' ? navigator.onLine : true
  );
  const [currentUser, setCurrentUser] = useState<User | null>(null);
  const [authFallbackNeeded, setAuthFallbackNeeded] = useState(false);
  const [installPromptEvent, setInstallPromptEvent] = useState<BeforeInstallPromptEvent | null>(
    null
  );

  const stateRef = useRef(state);
  stateRef.current = state;
  const undoStackRef = useRef<FieldhouseState[]>([]);
  const applyingRemoteRef = useRef(false);
  const lastLocalMutationMsRef = useRef(0);
  const dirtyLocalStorageRef = useRef(false);
  const dirtyFirestoreRef = useRef(false);
  const lastPushedUpdatedAtRef = useRef('');
  const inFlightFirestoreWritesRef = useRef(0);
  const hasCompletedInitialCloudMergeRef = useRef(false);
  const didUpgradeLegacyCloudRef = useRef(false);

  const themeMode: FieldhouseThemeMode = state.themeMode || 'pine';
  const viewDensity = resolveFieldOpsV370(state.fieldOpsV370).viewDensity;
  const activeProfile = resolveActiveProfile(state.profileOverride);
  const unsyncedMyScoutingCount = state.contacts.filter((c) => !c.syncedToMyScouting).length;

  useEffect(() => {
    document.documentElement.dataset.theme = themeMode;
    document.documentElement.dataset.density = viewDensity;
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute(
        'content',
        themeMode === 'daylight' ? '#f2f6f3' : themeMode === 'campfire' ? '#0c0907' : '#09130f'
      );
    }
  }, [themeMode, viewDensity]);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
  }, []);

  useEffect(() => {
    if (!toastMessage) return;
    const t = setTimeout(() => setToastMessage(null), 3800);
    return () => clearTimeout(t);
  }, [toastMessage]);

  useEffect(() => {
    const onOnline = () => setIsOnline(true);
    const onOffline = () => setIsOnline(false);
    const onBeforeInstall = (e: Event) => {
      e.preventDefault();
      setInstallPromptEvent(e as BeforeInstallPromptEvent);
    };

    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    window.addEventListener('beforeinstallprompt', onBeforeInstall);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
      window.removeEventListener('beforeinstallprompt', onBeforeInstall);
    };
  }, []);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get('nativeAuth') === '1') {
      setNativeAuthMode(true);
      params.delete('nativeAuth');
      const cleanQuery = params.toString();
      window.history.replaceState(
        {},
        '',
        `${window.location.pathname}${cleanQuery ? `?${cleanQuery}` : ''}`
      );
    }
    const action = params.get('action');
    if (action === 'log-contact') {
      setActiveTab('units');
      setContactTargetUnit('pack-358');
      setContactPrefill(null);
      setContactModalOpen(true);
    } else if (action === 'rule-checker') {
      setActiveTab('troop377');
      setTimeout(() => {
        document.getElementById('outing-rule-checker')?.scrollIntoView({ behavior: 'smooth' });
      }, 150);
    } else if (action === 'oley-rt') {
      setActiveTab('roundtable');
      setActiveOrg('district-rt');
    } else if (action === 'global-search') {
      setGlobalSearchOpen(true);
    }
  }, []);

  const activeSeasonalLens = useMemo(
    () => evaluateActiveSeasonalLens(state),
    [state]
  );
  const drawerHeaderPills = useMemo(
    () => buildAllDrawerHeaderSummaryPills(state),
    [state]
  );

  const pushWorkspaceToFirestore = useCallback(
    async (nextState: FieldhouseState, user: User) => {
      const wsPath = `fieldhouseWorkspaces/${user.uid}`;
      try {
        let candidateState = nextState;
        let payloadJson = JSON.stringify(candidateState);
        // Guard against 250,000-char Firestore rule ceiling by trimming nested vault checkpoints or raw base64 images on the wire if needed
        if (payloadJson.length > 240_000 && candidateState.platformV400?.checkpoints?.length) {
          candidateState = {
            ...candidateState,
            platformV400: {
              ...candidateState.platformV400,
              checkpoints: [],
            },
          };
          payloadJson = JSON.stringify(candidateState);
        }
        if (payloadJson.length > 240_000 && candidateState.customCoverPhotos) {
          const presetOnlyCovers = Object.fromEntries(
            Object.entries(candidateState.customCoverPhotos).filter(
              ([, v]) => !v.startsWith('data:image/')
            )
          );
          candidateState = {
            ...candidateState,
            customCoverPhotos: presetOnlyCovers,
          };
          payloadJson = JSON.stringify(candidateState);
        }
        await setDoc(doc(db, 'fieldhouseWorkspaces', user.uid), {
          ownerId: user.uid,
          payloadJson,
          schemaVersion: nextState.schemaVersion || 3,
          updatedAt: nextState.updatedAt,
        });
        setLastCloudSyncIso(new Date().toISOString());
      } catch (err) {
        if (String(err).includes('Missing or insufficient permissions')) {
          handleFirestoreError(err, OperationType.WRITE, wsPath);
        }
      }
    },
    []
  );

  const pushContactToFirestore = useCallback(async (entry: UnitContactEntry, user: User) => {
    const prefix = `${user.uid}_`;
    const firestoreDocId = entry.id.startsWith(prefix) ? entry.id : `${prefix}${entry.id}`;
    const contactPath = `unitContacts/${firestoreDocId}`;
    try {
      await setDoc(doc(db, 'unitContacts', firestoreDocId), {
        ownerId: user.uid,
        unitId: entry.unitId,
        unitName: entry.unitName,
        contactDate: entry.contactDate,
        contactFormat: entry.contactFormat,
        leadersSpokenWith: entry.leadersSpokenWith.slice(0, 400),
        strengthsObserved: entry.strengthsObserved.slice(0, 2000),
        collaborativeGoals: entry.collaborativeGoals.slice(0, 2000),
        followUpAction: entry.followUpAction.slice(0, 1000),
        followUpDueDate: entry.followUpDueDate.slice(0, 20),
        syncedToMyScouting: entry.syncedToMyScouting,
        createdAt: entry.createdAt,
        updatedAt: entry.updatedAt,
      });
    } catch (err) {
      if (String(err).includes('Missing or insufficient permissions')) {
        handleFirestoreError(err, OperationType.WRITE, contactPath);
      }
    }
  }, []);

  const commitState = useCallback(
    (updater: (prev: FieldhouseState) => FieldhouseState, recordUndo = true) => {
      lastLocalMutationMsRef.current = Date.now();
      dirtyLocalStorageRef.current = true;
      dirtyFirestoreRef.current = recordUndo || !applyingRemoteRef.current;
      setState((prev) => {
        if (recordUndo) {
          undoStackRef.current = [prev, ...undoStackRef.current].slice(0, 8);
          setCanUndo(true);
          setUndoDepth(undoStackRef.current.length);
        }
        const nowIso = new Date().toISOString();
        const computed = updater(prev);
        const next: FieldhouseState = {
          ...computed,
          season2Wave9Operations: recordUndo
            ? appendRecentFieldEditLog(
                computed.season2Wave9Operations,
                'Fieldhouse workspace updated',
                nowIso
              )
            : computed.season2Wave9Operations,
          updatedAt: nowIso,
        };
        stateRef.current = next;
        return next;
      });
    },
    []
  );

  // Debounced localStorage + throttled vault persistence (zero main-thread lag during rapid typing)
  useEffect(() => {
    if (!dirtyLocalStorageRef.current) return;
    const timer = window.setTimeout(() => {
      dirtyLocalStorageRef.current = false;
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(stateRef.current));
        saveSnapshotToVault(stateRef.current, 'Auto-Checkpoint', 30);
      } catch {
        // Ignore quota errors
      }
    }, 240);
    return () => window.clearTimeout(timer);
  }, [state]);

  // Guaranteed synchronous flush if tab closes or goes to background mid-debounce
  useEffect(() => {
    const flushNow = () => {
      if (!dirtyLocalStorageRef.current) return;
      dirtyLocalStorageRef.current = false;
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(stateRef.current));
      } catch {
        // Ignore quota errors
      }
    };
    const onVis = () => {
      if (document.visibilityState === 'hidden') flushNow();
    };
    window.addEventListener('pagehide', flushNow);
    window.addEventListener('beforeunload', flushNow);
    document.addEventListener('visibilitychange', onVis);
    return () => {
      window.removeEventListener('pagehide', flushNow);
      window.removeEventListener('beforeunload', flushNow);
      document.removeEventListener('visibilitychange', onVis);
    };
  }, []);

  // Debounced Firestore workspace push (coalesces rapid typing into 1 clean write after 1.2s pause)
  useEffect(() => {
    if (!dirtyFirestoreRef.current || applyingRemoteRef.current || !auth.currentUser) return;
    const timer = window.setTimeout(() => {
      const user = auth.currentUser;
      if (!user || !dirtyFirestoreRef.current || applyingRemoteRef.current) return;
      dirtyFirestoreRef.current = false;
      const snapshotToPush = stateRef.current;
      lastPushedUpdatedAtRef.current = snapshotToPush.updatedAt;
      inFlightFirestoreWritesRef.current += 1;
      void pushWorkspaceToFirestore(snapshotToPush, user).finally(() => {
        inFlightFirestoreWritesRef.current = Math.max(
          0,
          inFlightFirestoreWritesRef.current - 1
        );
      });
    }, 1200);
    return () => window.clearTimeout(timer);
  }, [state, pushWorkspaceToFirestore]);

  // Capture incoming PWA Web Share Target (?share_title=...&share_text=...&share_url=...) or ?action=dreambeans
  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const shareTitle = params.get('share_title') || '';
    const shareText = params.get('share_text') || '';
    const shareUrl = params.get('share_url') || '';
    const action = params.get('action');

    if (shareTitle || shareText || shareUrl) {
      const captured = createCapturedBeanFromShare(
        shareTitle,
        shareText,
        shareUrl,
        'Shared from Google Dreambeans / Android'
      );
      params.delete('share_title');
      params.delete('share_text');
      params.delete('share_url');
      const cleanQ = params.toString();
      window.history.replaceState(
        {},
        '',
        `${window.location.pathname}${cleanQ ? `?${cleanQ}` : ''}`
      );
      if (captured) {
        commitState((prev) => {
          const cur = resolveDreambeansBridge(prev.dreambeansBridge);
          return {
            ...prev,
            dreambeansBridge: {
              ...cur,
              deckExpanded: true,
              capturedBeans: [captured, ...cur.capturedBeans],
            },
          };
        });
        showToast(`Caught shared Dreambeans spark: "${captured.title}"`);
      }
      setTimeout(() => {
        document.getElementById('v380-dreambeans-deck')?.scrollIntoView({ behavior: 'smooth' });
      }, 150);
    } else if (action === 'dreambeans') {
      setTimeout(() => {
        document.getElementById('v380-dreambeans-deck')?.scrollIntoView({ behavior: 'smooth' });
      }, 150);
    }
  }, [commitState, showToast]);

  const handleUndoSteps = useCallback(
    (steps: number) => {
      const count = Math.max(1, Math.min(steps, undoStackRef.current.length));
      if (count === 0) return;
      let target: FieldhouseState | undefined;
      for (let i = 0; i < count; i += 1) {
        target = undoStackRef.current.shift();
      }
      if (!target) return;
      setCanUndo(undoStackRef.current.length > 0);
      setUndoDepth(undoStackRef.current.length);
      commitState(() => target!, false);
      showToast(count === 1 ? 'Undid last change' : `Rolled back ${count} recent edits`);
    },
    [commitState, showToast]
  );

  const handleUndo = useCallback(() => {
    handleUndoSteps(1);
  }, [handleUndoSteps]);

  // Global Keyboard Shortcuts: Cmd/Ctrl+K (Instant Fieldhouse Search), Cmd/Ctrl+Shift+K (Command Palette) & Cmd/Ctrl+Z (Undo)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        if (e.shiftKey) {
          setCommandPaletteOpen((open) => !open);
        } else {
          setGlobalSearchOpen((open) => !open);
        }
      } else if (
        (e.metaKey || e.ctrlKey) &&
        e.key.toLowerCase() === 'z' &&
        !['INPUT', 'TEXTAREA'].includes((e.target as HTMLElement)?.tagName || '')
      ) {
        if (undoStackRef.current.length > 0) {
          e.preventDefault();
          handleUndo();
        }
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [handleUndo]);

  const purgeRemoteContactsForUser = useCallback(async (user: User) => {
    try {
      const q = query(collection(db, 'unitContacts'), where('ownerId', '==', user.uid));
      const snap = await getDocs(q);
      await Promise.all(snap.docs.map((d) => deleteDoc(d.ref).catch(() => {})));
    } catch {
      // ignore offline or empty
    }
  }, []);

  // Entity-level conflict-free Firestore sync (echo-proof & non-blocking while typing)
  useEffect(() => {
    let unsubWorkspace: Unsubscribe | null = null;
    let unsubContacts: Unsubscribe | null = null;

    const unsubAuth = onAuthStateChanged(auth, (user) => {
      unsubWorkspace?.();
      unsubWorkspace = null;
      unsubContacts?.();
      unsubContacts = null;
      setCurrentUser(user);

      if (!user) {
        clearAccessToken();
        return;
      }

      const wsRef = doc(db, 'fieldhouseWorkspaces', user.uid);
      unsubWorkspace = onSnapshot(
        wsRef,
        (snap) => {
          if (snap.metadata.hasPendingWrites) return;
          if (!snap.exists()) {
            void pushWorkspaceToFirestore(stateRef.current, user);
            stateRef.current.contacts.forEach((c) => {
              void pushContactToFirestore(c, user);
            });
            return;
          }
          const data = snap.data();
          const remoteUpdatedAt = String(data?.updatedAt || '');
          // Ignore self-echoes or snapshots older than active local typing buffer
          if (
            !data?.payloadJson ||
            remoteUpdatedAt === stateRef.current.updatedAt ||
            remoteUpdatedAt === lastPushedUpdatedAtRef.current ||
            inFlightFirestoreWritesRef.current > 0 ||
            (dirtyFirestoreRef.current && Date.now() - lastLocalMutationMsRef.current < 2500)
          ) {
            return;
          }
          if (remoteUpdatedAt && remoteUpdatedAt < stateRef.current.updatedAt && hasCompletedInitialCloudMergeRef.current) {
            return;
          }
          try {
            const remoteState = JSON.parse(String(data.payloadJson)) as FieldhouseState;
            const remoteWasPreV3 = (remoteState.schemaVersion || 1) < 3;
            const merged = mergeFieldhouseStates(stateRef.current, remoteState);
            hasCompletedInitialCloudMergeRef.current = true;
            applyingRemoteRef.current = true;
            stateRef.current = merged;
            try {
              localStorage.setItem(STORAGE_KEY, JSON.stringify(merged));
            } catch {
              // ignore quota
            }
            setState(merged);
            applyingRemoteRef.current = false;
            if (remoteWasPreV3 && !didUpgradeLegacyCloudRef.current) {
              didUpgradeLegacyCloudRef.current = true;
              lastPushedUpdatedAtRef.current = merged.updatedAt;
              void pushWorkspaceToFirestore(merged, user);
              if (stateRef.current.contacts.length === 0) {
                void purgeRemoteContactsForUser(user);
              }
            }
          } catch {
            applyingRemoteRef.current = false;
          }
        },
        (err) => handleFirestoreError(err, OperationType.GET, `fieldhouseWorkspaces/${user.uid}`)
      );

      const contactsQuery = query(
        collection(db, 'unitContacts'),
        where('ownerId', '==', user.uid)
      );
      unsubContacts = onSnapshot(
        contactsQuery,
        (snap) => {
          if (snap.empty) return;
          const remoteContactsById = new Map<string, UnitContactEntry>();
          const deletedIds = new Set(
            resolveWave1Onboarding(stateRef.current).deletedContactIds
          );
          const prefix = `${user.uid}_`;
          snap.forEach((d) => {
            const c = d.data();
            const localId = d.id.startsWith(prefix) ? d.id.slice(prefix.length) : d.id;
            if (LEGACY_DEMO_CONTACT_IDS.has(localId) || deletedIds.has(localId)) {
              void deleteDoc(d.ref).catch(() => {});
              return;
            }
            remoteContactsById.set(localId, {
              id: localId,
              unitId: String(c.unitId || ''),
              unitName: String(c.unitName || ''),
              contactDate: String(c.contactDate || ''),
              contactFormat: c.contactFormat,
              leadersSpokenWith: String(c.leadersSpokenWith || ''),
              strengthsObserved: String(c.strengthsObserved || ''),
              collaborativeGoals: String(c.collaborativeGoals || ''),
              followUpAction: String(c.followUpAction || ''),
              followUpDueDate: String(c.followUpDueDate || ''),
              syncedToMyScouting: Boolean(c.syncedToMyScouting),
              createdAt: String(c.createdAt || ''),
              updatedAt: String(c.updatedAt || ''),
            });
          });

          setState((prev) => {
            const prevDeleted = new Set(resolveWave1Onboarding(prev).deletedContactIds);
            const mergedMap = new Map<string, UnitContactEntry>();
            prev.contacts.forEach((c) => {
              if (!prevDeleted.has(c.id)) mergedMap.set(c.id, c);
            });
            let changed = false;
            remoteContactsById.forEach((rc, id) => {
              if (prevDeleted.has(id)) return;
              const existing = mergedMap.get(id);
              if (!existing || rc.updatedAt > existing.updatedAt) {
                mergedMap.set(id, {
                  ...rc,
                  followUpCompleted: existing?.followUpCompleted || rc.followUpCompleted,
                });
                changed = true;
              }
            });
            if (!changed) return prev;
            const next = {
              ...prev,
              contacts: Array.from(mergedMap.values()),
            };
            try {
              localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
            } catch {
              // ignore
            }
            return next;
          });
          setLastCloudSyncIso(new Date().toISOString());
        },
        (err) => handleFirestoreError(err, OperationType.LIST, 'unitContacts')
      );
    });

    return () => {
      unsubWorkspace?.();
      unsubContacts?.();
      unsubAuth();
    };
  }, [pushWorkspaceToFirestore, pushContactToFirestore, purgeRemoteContactsForUser]);

  const syncWithFirestoreWorkspace = useCallback(
    async (user: User, mode: 'merge' | 'pull' | 'push') => {
      setCloudSyncBusy(true);
      try {
        const wsRef = doc(db, 'fieldhouseWorkspaces', user.uid);
        if (mode === 'push') {
          await pushWorkspaceToFirestore(stateRef.current, user);
          for (const c of stateRef.current.contacts) {
            await pushContactToFirestore(c, user);
          }
          showToast('Pushed full workspace to Google Cloud');
          return;
        }

        const snap = await getDoc(wsRef);
        if (!snap.exists() || !snap.data()?.payloadJson) {
          await pushWorkspaceToFirestore(stateRef.current, user);
          for (const c of stateRef.current.contacts) {
            await pushContactToFirestore(c, user);
          }
          showToast('Initialized Google Cloud workspace backup');
          return;
        }

        const remoteRaw = JSON.parse(String(snap.data()?.payloadJson)) as FieldhouseState;
        const resolvedState =
          mode === 'pull'
            ? normalizeLegacyBoilerplate(remoteRaw)
            : mergeFieldhouseStates(stateRef.current, remoteRaw);

        applyingRemoteRef.current = true;
        localStorage.setItem(STORAGE_KEY, JSON.stringify(resolvedState));
        setState(resolvedState);
        applyingRemoteRef.current = false;

        if (mode === 'merge') {
          await pushWorkspaceToFirestore(resolvedState, user);
          for (const c of resolvedState.contacts) {
            await pushContactToFirestore(c, user);
          }
          showToast(`Merged full workspace across devices (${user.email})`);
        } else {
          setLastCloudSyncIso(new Date().toISOString());
          showToast('Pulled latest full workspace from Google Cloud');
        }
      } catch {
        applyingRemoteRef.current = false;
        showToast('Cloud sync unavailable right now — local data is safe');
      } finally {
        setCloudSyncBusy(false);
      }
    },
    [pushWorkspaceToFirestore, pushContactToFirestore, showToast]
  );

  const handleSignInGoogle = async () => {
    try {
      setAuthFallbackNeeded(false);
      const cred = await signInWithPopup(auth, googleProvider);
      if (cred.user) {
        // Safe Get-Then-Merge so signing in on a blank new browser/phone never wipes cloud data!
        await syncWithFirestoreWorkspace(cred.user, 'merge');
      }
    } catch (err: unknown) {
      const code = (err as { code?: string })?.code || '';
      if (
        code === 'auth/popup-blocked' ||
        code === 'auth/popup-closed-by-user' ||
        code === 'auth/cancelled-popup-request' ||
        code === 'auth/unauthorized-domain'
      ) {
        setAuthFallbackNeeded(true);
      }
      showToast('Open in a full browser tab to complete Google Sign-In');
    }
  };

  const handleSignOutGoogle = async () => {
    clearAccessToken();
    await signOut(auth);
    showToast('Signed out of cloud sync — local data preserved');
  };

  const handleExecuteSelectiveClear = useCallback(
    (target: SelectiveClearTarget) => {
      const { nextState, purgedContactIds, summary } = applySelectiveSectionClear(
        stateRef.current,
        target
      );
      commitState(() => nextState);
      if (auth.currentUser && purgedContactIds.length > 0) {
        const uid = auth.currentUser.uid;
        purgedContactIds.forEach((cid) => {
          const docId = cid.startsWith(`${uid}_`) ? cid : `${uid}_${cid}`;
          void deleteDoc(doc(db, 'unitContacts', docId)).catch(() => {});
        });
      }
      showToast(summary);
    },
    [commitState, showToast]
  );

  const handleSaveContacts = (entries: UnitContactEntry[]) => {
    commitState((prev) => ({
      ...prev,
      contacts: [...entries, ...prev.contacts],
    }));
    if (auth.currentUser) {
      entries.forEach((entry) => {
        void pushContactToFirestore(entry, auth.currentUser!);
      });
    }
    showToast(
      entries.length > 1
        ? `Logged paired visit (${entries.map((e) => e.unitName).join(' & ')})`
        : `Logged visit for ${entries[0].unitName}`
    );
  };

  const handleUpdateExistingContact = (updated: UnitContactEntry) => {
    commitState((prev) => updateExistingContactInState(prev, updated));
    if (auth.currentUser) {
      void pushContactToFirestore(updated, auth.currentUser);
    }
    showToast(`Updated ${updated.unitName} contact (${updated.contactDate})`);
  };

  const handleDeleteExistingContact = (contactId: string) => {
    const target = stateRef.current.contacts.find((c) => c.id === contactId);
    commitState((prev) => deleteContactWithTombstoneInState(prev, contactId));
    if (auth.currentUser) {
      const uid = auth.currentUser.uid;
      const docId = contactId.startsWith(`${uid}_`) ? contactId : `${uid}_${contactId}`;
      void deleteDoc(doc(db, 'unitContacts', docId)).catch(() => {});
    }
    showToast(`Deleted contact log${target ? ` for ${target.unitName}` : ''}`);
  };

  const handleToggleContactSynced = (contactId: string) => {
    let updatedEntry: UnitContactEntry | null = null;
    commitState((prev) => ({
      ...prev,
      contacts: prev.contacts.map((c) => {
        if (c.id !== contactId) return c;
        updatedEntry = {
          ...c,
          syncedToMyScouting: !c.syncedToMyScouting,
          updatedAt: new Date().toISOString(),
        };
        return updatedEntry;
      }),
    }));
    if (updatedEntry && auth.currentUser) {
      void pushContactToFirestore(updatedEntry, auth.currentUser);
    }
  };

  const handleMarkAllContactsSynced = () => {
    const now = new Date().toISOString();
    const updatedList: UnitContactEntry[] = [];
    commitState((prev) => ({
      ...prev,
      contacts: prev.contacts.map((c) => {
        if (c.syncedToMyScouting) return c;
        const nextEntry = { ...c, syncedToMyScouting: true, updatedAt: now };
        updatedList.push(nextEntry);
        return nextEntry;
      }),
    }));
    if (auth.currentUser) {
      updatedList.forEach((entry) => void pushContactToFirestore(entry, auth.currentUser!));
    }
    showToast('Cleared my.scouting queue');
  };

  const handleImportScannedStation = (stationName: string, entries: StationJudgeEntry[]) => {
    commitState((prev) => {
      const sj = prev.stationJudge || DEFAULT_STATION_JUDGE;
      return {
        ...prev,
        stationJudge: {
          ...sj,
          multiStationScores: {
            ...(sj.multiStationScores || {}),
            [stationName]: entries,
          },
        },
      };
    });
    setActiveTab('roundtable');
  };

  const handleScanGearItem = (gearId: string, gearLabel: string, gearCategory: string) => {
    const statusOrder: QuartermasterItemStatus[] = [
      'Packed Ready',
      'Checked Out',
      'Returned Dry',
      'Needs Repair / Wet',
    ];
    let outcomeLabel = '';
    commitState((prev) => {
      const qm = prev.quartermasterDuty || DEFAULT_QUARTERMASTER_DUTY;
      const existing = qm.gearItems.find(
        (g) => g.id === gearId || g.label.toLowerCase() === gearLabel.toLowerCase()
      );
      if (existing) {
        const nextStatus =
          statusOrder[(statusOrder.indexOf(existing.status) + 1) % statusOrder.length];
        outcomeLabel = `${existing.label} → ${nextStatus}`;
        return {
          ...prev,
          quartermasterDuty: {
            ...qm,
            gearItems: qm.gearItems.map((g) =>
              g.id === existing.id ? { ...g, status: nextStatus } : g
            ),
          },
        };
      }
      outcomeLabel = `Added & Checked Out: ${gearLabel}`;
      return {
        ...prev,
        quartermasterDuty: {
          ...qm,
          gearItems: [
            ...qm.gearItems,
            {
              id: gearId || `qm-${Date.now()}`,
              label: gearLabel,
              category: gearCategory || 'Campcraft',
              status: 'Checked Out',
            },
          ],
        },
      };
    });
    setActiveTab('troop377');
    if (outcomeLabel) showToast(outcomeLabel);
  };

  const handleImportIcsEvents = (incoming: DistrictMilestone[]) => {
    let added = 0;
    commitState((prev) => {
      const res = mergeImportedMilestones(prev.milestones, incoming);
      added = res.addedCount;
      return {
        ...prev,
        milestones: res.merged,
      };
    });
    showToast(
      added > 0
        ? `Imported ${added} new calendar event${added === 1 ? '' : 's'} (.ics)`
        : 'All .ics calendar events were already on your schedule'
    );
  };

  const handleTriggerThunderReset = () => {
    commitState((prev) => ({
      ...prev,
      fieldSafety: {
        ...(prev.fieldSafety || DEFAULT_FIELD_SAFETY),
        lastThunderEpochMs: Date.now(),
      },
    }));
    showToast('Started 30:00 GTSS lightning hold timer');
  };

  const cycleThemeMode = () => {
    const order: FieldhouseThemeMode[] = ['pine', 'campfire', 'daylight'];
    const nextMode = order[(order.indexOf(themeMode) + 1) % order.length];
    commitState((prev) => ({ ...prev, themeMode: nextMode }), false);
  };

  const handleSelectFocusLens = (lens: FocusLensId) => {
    commitState((prev) => ({ ...prev, focusLens: lens }), false);
    if (lens === 'commissioner') setActiveTab('units');
    if (lens === 'roundtable') setActiveTab('roundtable');
    if (lens === 'campout') setActiveTab('troop377');
  };

  const navItems: { id: TabId; label: string; icon: React.ReactNode }[] = [
    { id: 'units', label: 'My Units', icon: <Compass className="h-5 w-5" /> },
    { id: 'roundtable', label: 'Roundtable', icon: <Tent className="h-5 w-5" /> },
    { id: 'troop377', label: 'Troop 377', icon: <Flame className="h-5 w-5" /> },
    { id: 'policy2027', label: '2027 Rules', icon: <BookOpen className="h-5 w-5" /> },
  ];

  const openMonthlyDistrictReport = useCallback(() => {
    const reportMd = buildMonthlyFrontierReport(stateRef.current);
    const todayStr = new Date().toISOString().slice(0, 10);
    setQrModalPayload({
      mode: 'report',
      title: `Frontier District Monthly Field Report (${todayStr})`,
      subtitle: `${activeProfile.name} • ${activeProfile.district}`,
      qrText: `Frontier Fieldhouse Report (${todayStr})\nhttps://frontier-fieldhouse.cloud.run`,
      fullText: reportMd,
    });
  }, [activeProfile.district, activeProfile.name]);

  const pixelDeepLink = currentUser
    ? `frontierfieldhouse://auth?${new URLSearchParams({
        uid: currentUser.uid,
        email: currentUser.email || '',
        name: currentUser.displayName || '',
        refreshToken: currentUser.refreshToken || '',
      }).toString()}`
    : null;

  return (
    <div className="fieldhouse-shell min-h-screen flex">
      {/* DESKTOP LEFT NAVIGATION RAIL (≥1024px) */}
      <aside
        className="hidden lg:flex w-60 shrink-0 flex-col justify-between p-4 sticky top-0 h-screen"
        style={{
          backgroundColor: 'var(--fh-surface-low)',
          borderRight: '1px solid var(--fh-outline)',
        }}
      >
        <div className="space-y-5">
          <div className="flex items-center gap-3 px-1">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl"
              style={{
                backgroundColor: 'var(--fh-surface-high)',
                color: 'var(--fh-primary)',
              }}
            >
              <Compass className="h-5 w-5" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-1.5">
                <span className="truncate text-sm font-extrabold">Frontier Fieldhouse</span>
                {!isOnline ? (
                  <WifiOff className="h-3.5 w-3.5 text-amber-300 shrink-0" />
                ) : currentUser ? (
                  <Cloud className="h-3.5 w-3.5 text-emerald-400 shrink-0" />
                ) : null}
              </div>
              <p className="truncate text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {activeProfile.name} · #{activeProfile.bsaId}
              </p>
            </div>
          </div>

          <nav aria-label="Desktop Navigation" className="space-y-1">
            {navItems.map((tab) => {
              const active = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => {
                    selectPrimaryTab(tab.id);
                    window.scrollTo({ top: 0, behavior: 'smooth' });
                  }}
                  className={`flex w-full items-center gap-3 rounded-2xl px-3.5 py-2.5 text-xs font-extrabold transition ${
                    active ? 'fh-btn-primary shadow-sm' : 'opacity-75 hover:opacity-100'
                  }`}
                >
                  {tab.icon}
                  <span>{tab.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="space-y-1.5 pt-4" style={{ borderTop: '1px solid var(--fh-outline)' }}>
          <button
            type="button"
            onClick={() => setQrScannerOpen(true)}
            className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-bold opacity-80 hover:opacity-100"
          >
            <QrCode className="h-4 w-4" />
            <span>Scan Station QR</span>
          </button>
          <button
            type="button"
            onClick={openMonthlyDistrictReport}
            className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-bold opacity-80 hover:opacity-100"
          >
            <FileText className="h-4 w-4" />
            <span>Monthly District Report</span>
          </button>
          <button
            type="button"
            onClick={() => setSettingsOpen(true)}
            className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-bold opacity-80 hover:opacity-100"
          >
            <Settings className="h-4 w-4" />
            <span>Settings &amp; Sync</span>
          </button>
        </div>
      </aside>

      {/* PRIMARY VIEWPORT COLUMN */}
      <div className="flex-1 min-w-0 flex flex-col">
        <HeaderMilestones
          milestones={state.milestones}
          units={state.units}
          profileOverride={state.profileOverride}
          privacyBlurMode={Boolean(state.privacyBlurMode)}
          onTogglePrivacyBlur={() => {
            const v400 = state.platformV400;
            const hasLock = Boolean(v400?.vaultPinHash || v400?.vaultPasskeyCredentialId);
            if (state.privacyBlurMode && hasLock) {
              selectPrimaryTab('units');
              setUcRollupSection('vault');
              setTimeout(() => {
                document
                  .getElementById('v400-vault-checkpoints')
                  ?.scrollIntoView({ behavior: 'smooth' });
              }, 120);
              showToast('Commissioner Vault locked — unlock with Biometric Passkey or PIN');
              return;
            }
            const nextVal = !state.privacyBlurMode;
            commitState((prev) => ({ ...prev, privacyBlurMode: nextVal }), false);
            showToast(
              nextVal
                ? 'Tabletop Privacy Shield ON — coaching notes hidden'
                : 'Tabletop Privacy Shield OFF'
            );
          }}
          frontierOnly={state.frontierOnlyFilter}
          themeMode={themeMode}
          onCycleThemeMode={cycleThemeMode}
          onToggleFrontierOnly={() =>
            commitState(
              (prev) => ({ ...prev, frontierOnlyFilter: !prev.frontierOnlyFilter }),
              false
            )
          }
          onOpenQuickContact={() => {
            setContactTargetUnit(selectedUnitId || 'pack-358');
            setContactPrefill(null);
            setContactModalOpen(true);
          }}
          onOpenUnitContact={(unitTarget) => {
            setContactTargetUnit(unitTarget);
            setContactPrefill(null);
            setContactModalOpen(true);
          }}
          onOpenCommandPalette={() => setGlobalSearchOpen(true)}
          onOpenMonthlyReport={openMonthlyDistrictReport}
          onOpenRedLantern={() => setRedLanternOpen(true)}
          onOpenGmailCalendarSync={() => setGmailCalendarSyncOpen(true)}
          onOpenSettings={() => setSettingsOpen(true)}
          onOpenInboxAndSchedule={() => setInboxScheduleModalOpen(true)}
          unsyncedMyScoutingCount={unsyncedMyScoutingCount}
          onOpenMyScoutingQueue={() => setMyScoutingQueueOpen(true)}
          isOnline={isOnline}
          cloudSyncedUserEmail={currentUser?.email ?? null}
        />

        {inboxScheduleModalOpen && (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4 backdrop-blur-sm"
            onClick={() => setInboxScheduleModalOpen(false)}
            role="dialog"
            aria-modal="true"
            aria-label="Inbox and Schedule"
          >
            <div
              onClick={(e) => e.stopPropagation()}
              className="fieldhouse-card max-h-[88vh] w-full max-w-2xl overflow-y-auto p-5 sm:p-6 space-y-5"
            >
              <div className="flex items-center justify-between gap-3">
                <h2 className="text-lg font-bold">Inbox &amp; Schedule</h2>
                <button
                  type="button"
                  onClick={() => setInboxScheduleModalOpen(false)}
                  className="fh-btn-tonal px-3.5 py-1.5 text-xs"
                >
                  Close
                </button>
              </div>

              <MilestoneAndTonightStrip
                milestones={state.milestones}
                units={state.units}
                frontierOnly={state.frontierOnlyFilter}
                onToggleFrontierOnly={() =>
                  commitState(
                    (prev) => ({ ...prev, frontierOnlyFilter: !prev.frontierOnlyFilter }),
                    false
                  )
                }
                onOpenUnitContact={(unitTarget) => {
                  setInboxScheduleModalOpen(false);
                  setContactTargetUnit(unitTarget);
                  setContactPrefill(null);
                  setContactModalOpen(true);
                }}
                onOpenIcsImport={() => {
                  setInboxScheduleModalOpen(false);
                  setIcsImportOpen(true);
                }}
                scheduleManagerOpen={scheduleManagerOpen}
                onToggleScheduleManager={() => setScheduleManagerOpen((v) => !v)}
                onAddMilestone={(ms) => {
                  commitState((prev) => ({
                    ...prev,
                    milestones: [...prev.milestones, ms].sort((a, b) =>
                      a.date.localeCompare(b.date)
                    ),
                  }));
                  showToast(`Added "${ms.title}" (${ms.date})`);
                }}
                onDeleteMilestone={(id) => {
                  commitState((prev) => ({
                    ...prev,
                    milestones: prev.milestones.filter((m) => m.id !== id),
                  }));
                  showToast('Removed schedule item');
                }}
              />

              {scheduleManagerOpen && (
                <Wave4MilestoneRadarCrudCard
                  milestones={state.milestones}
                  frontierOnly={state.frontierOnlyFilter}
                  onReplaceMilestones={(nextMilestones) =>
                    commitState((prev) => ({ ...prev, milestones: nextMilestones }))
                  }
                  onToast={showToast}
                />
              )}

              <TonightsMissionCommandBar
                state={state}
                onUpdateSeason2Wave5={(updatedS2W5) =>
                  commitState((prev) => ({
                    ...prev,
                    season2Wave5Operations: updatedS2W5,
                  }))
                }
                onUpdateSeason2Wave10={(updatedS2W10) =>
                  commitState((prev) => ({
                    ...prev,
                    season2Wave10Operations: updatedS2W10,
                  }))
                }
                onNavigateTarget={(targetTab, targetUnitId) => {
                  setInboxScheduleModalOpen(false);
                  if (targetUnitId) {
                    selectOrgWorkspace(`unit:${targetUnitId}` as ActiveOrgSectionId);
                  } else {
                    selectPrimaryTab(targetTab);
                  }
                }}
                onOpenContactLogger={(unitTarget, prefillGoal) => {
                  setInboxScheduleModalOpen(false);
                  setEditingContact(null);
                  setContactTargetUnit(unitTarget || selectedUnitId || 'pack-307');
                  setContactPrefill(
                    prefillGoal
                      ? {
                          goals: prefillGoal,
                          followUp: 'Follow up before next Frontier Roundtable',
                        }
                      : null
                  );
                  setContactModalOpen(true);
                }}
                onOpenGlobalSearch={() => {
                  setInboxScheduleModalOpen(false);
                  setGlobalSearchOpen(true);
                }}
                onOpenMyScoutingQueue={() => {
                  setInboxScheduleModalOpen(false);
                  setMyScoutingQueueOpen(true);
                }}
                onToast={showToast}
              />
            </div>
          </div>
        )}

        <main className="mx-auto w-full max-w-6xl flex-1 px-4 sm:px-8 pt-5 pb-32 lg:pb-16 space-y-6">
          {/* Native Pixel App Cloud Sync Handoff Banner (?nativeAuth=1) */}
          {nativeAuthMode && (
            <section className="fieldhouse-card p-5 sm:p-6 space-y-3 border border-amber-400/40">
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-extrabold text-amber-300">
                  Pixel App Cloud Sync Bridge
                </span>
                <button
                  type="button"
                  onClick={() => setNativeAuthMode(false)}
                  className="text-xs font-bold opacity-70 hover:opacity-100"
                >
                  Dismiss
                </button>
              </div>
              {!currentUser ? (
                <button
                  type="button"
                  onClick={handleSignInGoogle}
                  className="fh-btn-primary inline-flex h-11 w-full items-center justify-center text-xs"
                >
                  Sign in with Google to Link Pixel App
                </button>
              ) : (
                pixelDeepLink && (
                  <a
                    href={pixelDeepLink}
                    className="fh-btn-primary inline-flex h-11 w-full items-center justify-center text-xs"
                  >
                    Return to Frontier Fieldhouse Pixel App ({currentUser.email})
                  </a>
                )
              )}
            </section>
          )}

          {/* ================================================================
              ROLE 1: MY 6 UNITS (UNIT COMMISSIONER)
              ================================================================ */}
          {activeTab === 'units' &&
            (activeOrg.startsWith('unit:') ? (
              <SingleUnitDedicatedWorkspace
                state={state}
                unitId={activeOrg.slice(5)}
                privacyBlurMode={Boolean(state.privacyBlurMode)}
                onSelectOrg={selectOrgWorkspace}
                onUpdateUnit={(updatedUnit) =>
                  commitState((prev) => ({
                    ...prev,
                    units: prev.units.map((u) => (u.id === updatedUnit.id ? updatedUnit : u)),
                  }))
                }
                onOpenContactLogger={(unitTarget, prefill) => {
                  setEditingContact(null);
                  setContactTargetUnit(unitTarget);
                  setContactPrefill(prefill ?? null);
                  setContactModalOpen(true);
                }}
                onEditContact={(entry) => {
                  setEditingContact(entry);
                  setContactTargetUnit(entry.unitId);
                  setContactPrefill(null);
                  setContactModalOpen(true);
                }}
                onDeleteContact={handleDeleteExistingContact}
                onOpenParkingLotPrep={(uid) => setParkingLotPrepUnitId(uid)}
                onSaveVoiceContacts={handleSaveContacts}
                onToggleContactSynced={handleToggleContactSynced}
                onToggleFollowUpCompleted={(contactId) =>
                  commitState((prev) => ({
                    ...prev,
                    contacts: prev.contacts.map((c) =>
                      c.id === contactId
                        ? {
                            ...c,
                            followUpCompleted: !c.followUpCompleted,
                            updatedAt: new Date().toISOString(),
                          }
                        : c
                    ),
                  }))
                }
                onUpdateV400={(updatedV400) =>
                  commitState((prev) => ({ ...prev, platformV400: updatedV400 }))
                }
                onIncrementUspRecognitionCount={(unitId, count) =>
                  commitState((prev) => {
                    const rec =
                      prev.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
                    return {
                      ...prev,
                      commissionerRecognition: {
                        ...rec,
                        unitServicePlanCheckins: {
                          ...rec.unitServicePlanCheckins,
                          [unitId]: count,
                        },
                      },
                    };
                  })
                }
                onUpdateV430={(updatedV430) =>
                  commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
                }
                onUpdateV390={(updatedV390) =>
                  commitState((prev) => ({ ...prev, flagshipV390: updatedV390 }), false)
                }
                onUpdateWave5={(updatedW5) =>
                  commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                }
                onUpdateWave6={(updatedW6) =>
                  commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                }
                onUpdateWave7={(updatedW7) =>
                  commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                }
                onUpdateWave8={(updatedW8) =>
                  commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                }
                onUpdateWave9={(updatedW9) =>
                  commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                }
                onUpdateWave10={(updatedW10) =>
                  commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                }
                onUpdateSeason2Wave1={(updatedS2W1) =>
                  commitState((prev) => ({ ...prev, season2Wave1Operations: updatedS2W1 }))
                }
                onUpdateSeason2Wave3={(updatedS2W3) =>
                  commitState((prev) => ({ ...prev, season2Wave3Operations: updatedS2W3 }))
                }
                onUpdateSeason2Wave4={(updatedS2W4) =>
                  commitState((prev) => ({ ...prev, season2Wave4Operations: updatedS2W4 }))
                }
                onOpenQuickSetup={(uid) => setGuidedSetupUnitId(uid)}
                onOpenSelectiveClear={(uid) => {
                  setSelectiveClearUnitId(uid);
                  setSelectiveClearOpen(true);
                }}
                onOpenCoverPicker={setCoverPickerTarget}
                onToast={showToast}
              />
            ) : (
              <div className="space-y-6">
                {ucRollupSection !== 'overview' && (
                  <div className="flex items-center justify-between gap-3">
                    <button
                      type="button"
                      onClick={() => setUcRollupSection('overview')}
                      className="fh-btn-tonal px-4 py-2 text-xs font-bold"
                    >
                      ← My 6 Units
                    </button>
                    <span className="text-sm font-bold">
                      {ucRollupSection === 'renewals'
                        ? 'Bridging & Renewals'
                        : ucRollupSection === 'corps'
                          ? 'Awards & UC Team'
                          : 'Voice & Vault'}
                    </span>
                  </div>
                )}

                {ucRollupSection === 'overview' && (
                  <div className="space-y-6">
                    <PhotoStageHero
                      imageSrc={resolveStoredCoverToSrc(
                        state.customCoverPhotos?.['tab:units'],
                        'blue-mountain-vista'
                      )}
                      imageAlt="Hawk Mountain ridge overlook above eastern Pennsylvania forest valleys"
                      eyebrow={`${activeProfile.district} · 4 Packs & 2 Troops`}
                      title="My 6 Units"
                      subtitle="Packs 307F · 333F · 358B · 585F & Troops 358B · 585F"
                      primaryAction={{
                        label: '+ Log Visit',
                        onClick: () => {
                          setEditingContact(null);
                          setContactTargetUnit(selectedUnitId || 'pack-358');
                          setContactPrefill(null);
                          setContactModalOpen(true);
                        },
                      }}
                      secondarySlot={
                        <ChangeCoverGlassPill
                          onClick={() =>
                            setCoverPickerTarget({
                              coverKey: 'tab:units',
                              title: 'My 6 Units',
                              fallbackPresetId: 'blue-mountain-vista',
                            })
                          }
                        />
                      }
                    />

                    <UnitsHubTab
                      controlledSection="portfolio"
                      hideSubNav
                      hideHero
                      hideStackedExtras
                      fullState={state}
                      customCoverPhotos={state.customCoverPhotos}
                      onOpenCoverPicker={setCoverPickerTarget}
                      units={state.units}
                      contacts={state.contacts}
                      recognition={state.commissionerRecognition}
                      profileOverride={state.profileOverride}
                      privacyBlurMode={Boolean(state.privacyBlurMode)}
                      nextRoundtableDate={state.roundtable.nextMeetingDate}
                      nextRoundtableLocation={state.roundtable.location}
                      outreach={state.droppedYouthOutreach}
                      aolCrossover={state.aolCrossover}
                      onUpdateAolCrossover={(updatedAol) =>
                        commitState((prev) => ({ ...prev, aolCrossover: updatedAol }))
                      }
                      fieldOpsV370={state.fieldOpsV370}
                      onUpdateFieldOpsV370={(updatedV370) =>
                        commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }))
                      }
                      jumpTargetId={jumpTargetId}
                      renewalChecklist={state.renewalBridgingChecklist}
                      selectedUnitId={selectedUnitId}
                      onSelectUnitId={setSelectedUnitId}
                      onOpenDedicatedUnitWorkspace={(uid) =>
                        selectOrgWorkspace(`unit:${uid}` as ActiveOrgSectionId)
                      }
                      onOpenContactLogger={(unitTarget, prefill) => {
                        setEditingContact(null);
                        setContactTargetUnit(unitTarget);
                        setContactPrefill(prefill ?? null);
                        setContactModalOpen(true);
                      }}
                      onEditContact={(entry) => {
                        setEditingContact(entry);
                        setContactTargetUnit(entry.unitId);
                        setContactPrefill(null);
                        setContactModalOpen(true);
                      }}
                      onDeleteContact={handleDeleteExistingContact}
                      onUpdateUnit={(updatedUnit) =>
                        commitState((prev) => ({
                          ...prev,
                          units: prev.units.map((u) =>
                            u.id === updatedUnit.id ? updatedUnit : u
                          ),
                        }))
                      }
                      onReplaceUnits={(updatedUnits) =>
                        commitState((prev) => ({
                          ...prev,
                          units: updatedUnits,
                        }))
                      }
                      onToggleFollowUpCompleted={(contactId) =>
                        commitState((prev) => ({
                          ...prev,
                          contacts: prev.contacts.map((c) =>
                            c.id === contactId
                              ? {
                                  ...c,
                                  followUpCompleted: !c.followUpCompleted,
                                  updatedAt: new Date().toISOString(),
                                }
                              : c
                          ),
                        }))
                      }
                      onUpdateRecognition={(updatedRec) =>
                        commitState((prev) => ({
                          ...prev,
                          commissionerRecognition: updatedRec,
                        }))
                      }
                      onToggleContactSynced={handleToggleContactSynced}
                      onMarkAllContactsSynced={handleMarkAllContactsSynced}
                      onUpdateOutreach={(updatedOutreach) =>
                        commitState((prev) => ({
                          ...prev,
                          droppedYouthOutreach: updatedOutreach,
                        }))
                      }
                      onToggleRenewalItem={(itemId) =>
                        commitState((prev) => ({
                          ...prev,
                          renewalBridgingChecklist: prev.renewalBridgingChecklist.map((item) =>
                            item.id === itemId
                              ? { ...item, completed: !item.completed }
                              : item
                          ),
                        }))
                      }
                      onAddRenewalItem={(label, dueDate) =>
                        commitState((prev) => ({
                          ...prev,
                          renewalBridgingChecklist: [
                            ...prev.renewalBridgingChecklist,
                            {
                              id: `ren-${Date.now()}`,
                              label,
                              completed: false,
                              dueDate: dueDate || undefined,
                            },
                          ],
                        }))
                      }
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onOpenMonthlyReport={openMonthlyDistrictReport}
                      onOpenQuickUnitSetup={(uid) => setGuidedSetupUnitId(uid)}
                      onOpenMyScoutingQueue={() => setMyScoutingQueueOpen(true)}
                      onOpenBatchMetricsModal={() => setBatchMetricsOpen(true)}
                      onOpenParkingLotPrep={(uid) => setParkingLotPrepUnitId(uid)}
                      onToast={showToast}
                    />

                    <CollapsibleToolsSection
                      title="Youth PLC & Den Onboarding, Seasonal Archive, Smart Coach, Charter & Camp"
                      subtitle="Grouped into 3 focused tabs: Smart Coach/PLC & Archive, Den Onboarding/Camp & BALOO, and Charter/Key-3 & Matrix"
                      toolCount={21}
                      preferredCategoryId={activeSeasonalLens.meta.preferredUnitsCategoryId}
                      summaryPills={drawerHeaderPills.unitsDrawerPills}
                      categories={[
                        {
                          id: 'coaching',
                          label: 'Smart Coach, Youth PLC & Archive',
                          childIndices: [0, 19, 18, 3, 4, 11, 12, 17],
                        },
                        {
                          id: 'program',
                          label: 'Den Onboarding, Camp & BALOO',
                          childIndices: [20, 1, 2, 5, 8, 9, 15],
                        },
                        {
                          id: 'leadership',
                          label: 'Charter, Key-3, Peer-UC & Matrix',
                          childIndices: [6, 7, 10, 13, 14, 16],
                        },
                      ]}
                    >
                      <SmartCoachingSuggestionEngineCard
                        state={state}
                        onStartCoachingContact={(
                          uid,
                          collaborativeGoal,
                          followUpAction
                        ) => {
                          setEditingContact(null);
                          setContactTargetUnit(uid);
                          setContactPrefill({
                            goals: collaborativeGoal,
                            followUp: followUpAction,
                          });
                          setContactModalOpen(true);
                        }}
                        onToast={showToast}
                      />

                      <UnitOutdoorCamporeeReadinessCard
                        state={state}
                        onUpdateSeason2Wave4={(updatedS2W4) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave4Operations: updatedS2W4,
                          }))
                        }
                        onToast={showToast}
                      />

                      <CubPackProgramAndBalooCoachingCard
                        state={state}
                        onUpdateSeason2Wave3={(updatedS2W3) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave3Operations: updatedS2W3,
                          }))
                        }
                        onToast={showToast}
                      />

                      <UnitMetricsTrendAndSparklineCard
                        state={state}
                        onUpdateUnit={(updatedUnit) =>
                          commitState((prev) => ({
                            ...prev,
                            units: prev.units.map((u) =>
                              u.id === updatedUnit.id ? updatedUnit : u
                            ),
                          }))
                        }
                        onToast={showToast}
                      />

                      <MeetingNightObservationCard
                        state={state}
                        onUpdateSeason2Wave1={(updatedS2W1) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave1Operations: updatedS2W1,
                          }))
                        }
                        onToast={showToast}
                      />

                      <UnitAnnualProgramCapstoneCard
                        state={state}
                        onUpdateWave10={(updatedW10) =>
                          commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                        }
                        onToast={showToast}
                      />

                      <Key3SuccessionAndTrainingCard
                        state={state}
                        onUpdateWave5={(updatedW5) =>
                          commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                        }
                        onToast={showToast}
                      />

                      <UnitAdultTrainingAndSafeguardingCard
                        state={state}
                        onUpdateWave9={(updatedW9) =>
                          commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                        }
                        onToast={showToast}
                      />

                      <UnitRecruitmentAndBeAScoutCard
                        state={state}
                        onUpdateWave6={(updatedW6) =>
                          commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                        }
                        onToast={showToast}
                      />

                      <UnitAdvancementAndScoutbookCard
                        state={state}
                        onUpdateWave7={(updatedW7) =>
                          commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                        }
                        onToast={showToast}
                      />

                      <UnitRetentionAndPulseCard
                        state={state}
                        onUpdateWave8={(updatedW8) =>
                          commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                        }
                        onToast={showToast}
                      />

                      <Wave2FollowUpAndYptRadarCard
                        state={state}
                        onToggleFollowUpCompleted={(contactId) =>
                          commitState((prev) => ({
                            ...prev,
                            contacts: prev.contacts.map((c) =>
                              c.id === contactId
                                ? {
                                    ...c,
                                    followUpCompleted: !c.followUpCompleted,
                                    updatedAt: new Date().toISOString(),
                                  }
                                : c
                            ),
                          }))
                        }
                        onEditContact={(entry) => {
                          setEditingContact(entry);
                          setContactTargetUnit(entry.unitId);
                          setContactPrefill(null);
                          setContactModalOpen(true);
                        }}
                        onSelectUnit={(uid) =>
                          selectOrgWorkspace(`unit:${uid}` as ActiveOrgSectionId)
                        }
                        onUpdateUnit={(updatedUnit) =>
                          commitState((prev) => ({
                            ...prev,
                            units: prev.units.map((u) =>
                              u.id === updatedUnit.id ? updatedUnit : u
                            ),
                          }))
                        }
                        onOpenBatchMetricsModal={() => setBatchMetricsOpen(true)}
                        onOpenParkingLotPrep={(uid) => setParkingLotPrepUnitId(uid)}
                        onToast={showToast}
                      />

                      <UnitMomentumForecastCard
                        state={state}
                        onSelectUnit={(uid) =>
                          selectOrgWorkspace(`unit:${uid}` as ActiveOrgSectionId)
                        }
                        onStartCoachingLog={(uid, recommendedMove) => {
                          setContactTargetUnit(uid);
                          setContactPrefill({
                            goals: recommendedMove,
                            followUp: 'Check progress before next Oley Roundtable',
                          });
                          setContactModalOpen(true);
                        }}
                      />

                      <UnitsHubTab
                        controlledSection="matrix"
                        hideSubNav
                        hideHero
                        hideStackedExtras
                        units={state.units}
                        contacts={state.contacts}
                        recognition={state.commissionerRecognition}
                        profileOverride={state.profileOverride}
                        outreach={state.droppedYouthOutreach}
                        renewalChecklist={state.renewalBridgingChecklist}
                        selectedUnitId={selectedUnitId}
                        onSelectUnitId={(uid) =>
                          selectOrgWorkspace(`unit:${uid}` as ActiveOrgSectionId)
                        }
                        onOpenContactLogger={(unitTarget, prefill) => {
                          setEditingContact(null);
                          setContactTargetUnit(unitTarget);
                          setContactPrefill(prefill ?? null);
                          setContactModalOpen(true);
                        }}
                        onUpdateUnit={(updatedUnit) =>
                          commitState((prev) => ({
                            ...prev,
                            units: prev.units.map((u) =>
                              u.id === updatedUnit.id ? updatedUnit : u
                            ),
                          }))
                        }
                        onUpdateRecognition={(updatedRec) =>
                          commitState((prev) => ({
                            ...prev,
                            commissionerRecognition: updatedRec,
                          }))
                        }
                        onToggleContactSynced={handleToggleContactSynced}
                        onMarkAllContactsSynced={handleMarkAllContactsSynced}
                        onUpdateOutreach={(updatedOutreach) =>
                          commitState((prev) => ({
                            ...prev,
                            droppedYouthOutreach: updatedOutreach,
                          }))
                        }
                        onToggleRenewalItem={() => {}}
                        onAddRenewalItem={() => {}}
                        onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                        onOpenMonthlyReport={openMonthlyDistrictReport}
                        onToast={showToast}
                      />

                      <CharterPartnerAndVisibilityCard
                        state={state}
                        onUpdateSeason2Wave6={(updatedS2W6) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave6Operations: updatedS2W6,
                          }))
                        }
                        onToast={showToast}
                      />

                      <SixUnitSummerAndDayCampTrackerCard
                        state={state}
                        onUpdateSeason2Wave7={(updatedS2W7) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave7Operations: updatedS2W7,
                          }))
                        }
                        onToast={showToast}
                      />

                      <PeerUcHandoffAndDoctorateCalculatorCard
                        state={state}
                        onUpdateSeason2Wave8={(updatedS2W8) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave8Operations: updatedS2W8,
                          }))
                        }
                        onToast={showToast}
                      />

                      <OfflineResilienceAndFirewallSuiteCard
                        state={state}
                        undoDepthCount={undoDepth}
                        onUndoSteps={handleUndoSteps}
                        onApplyHealedState={(healed, repairs) => {
                          commitState(() => healed);
                          showToast(
                            repairs > 0
                              ? `Self-Healer repaired ${repairs} anomaly(s)`
                              : 'Storage verified 100% healthy — 0 anomalies found'
                          );
                        }}
                        onUpdateSeason2Wave9={(updatedS2W9) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave9Operations: updatedS2W9,
                          }))
                        }
                        onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                        onToast={showToast}
                      />

                      <SeasonalModesAndMultiYearArchiveCard
                        state={state}
                        onUpdateSeason2Wave10={(updatedS2W10) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave10Operations: updatedS2W10,
                          }))
                        }
                        onApplyRolledForwardState={(rolledState, archivedLabel) => {
                          commitState(() => rolledState);
                          showToast(
                            `Archived ${archivedLabel} & rolled workspace forward — rosters & venues preserved`
                          );
                        }}
                        onNavigateTab={(targetTab) => selectPrimaryTab(targetTab)}
                        onToast={showToast}
                      />

                      <TroopPatrolMethodAndPlcCoachingCard
                        state={state}
                        defaultTroopId="troop-358"
                        showTroop377AsmMatrix={false}
                        onUpdateSeason2Wave11={(updatedS2W11) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave11Operations: updatedS2W11,
                          }))
                        }
                        onToast={showToast}
                      />

                      <PackDenLeaderAndLionTigerActivationCard
                        state={state}
                        onUpdateSeason2Wave12={(updatedS2W12) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave12Operations: updatedS2W12,
                          }))
                        }
                        onToast={showToast}
                      />
                    </CollapsibleToolsSection>

                    <div className="fieldhouse-card p-5 space-y-3">
                      <span className="block text-sm font-bold">
                        More Commissioner Workspaces
                      </span>
                      <div className="flex flex-wrap items-center gap-2.5">
                        <button
                          type="button"
                          onClick={() => setUcRollupSection('renewals')}
                          className="fh-btn-tonal px-4 py-2 text-xs"
                        >
                          Bridging &amp; Renewals
                        </button>
                        <button
                          type="button"
                          onClick={() => setUcRollupSection('corps')}
                          className="fh-btn-tonal px-4 py-2 text-xs"
                        >
                          Awards &amp; UC Team
                        </button>
                        <button
                          type="button"
                          onClick={() => setUcRollupSection('vault')}
                          className="fh-btn-tonal px-4 py-2 text-xs"
                        >
                          Voice &amp; Vault
                        </button>
                      </div>
                    </div>
                  </div>
                )}

                {ucRollupSection === 'renewals' && (
                  <div className="space-y-6">
                    <Wave4PairedCharterSynergyCard
                      state={state}
                      onUpdateWave4={(updatedW4) =>
                        commitState((prev) => ({ ...prev, wave4Operations: updatedW4 }))
                      }
                      onOpenPairedVisitLog={(pairedTarget) => {
                        setEditingContact(null);
                        setContactTargetUnit(pairedTarget);
                        setContactPrefill(null);
                        setContactModalOpen(true);
                      }}
                      onToast={showToast}
                    />

                    <Wave3AolBridgingAndPairedSynergyCard
                      state={state}
                      onUpdateWave3={(updatedW3) =>
                        commitState((prev) => ({ ...prev, wave3Operations: updatedW3 }))
                      }
                      onToast={showToast}
                    />

                    <CollapsibleToolsSection
                      title="4-Pack AOL Retention Matchmaker, Budget & Feb 2028, 12-Mo Outdoor, Den Chiefs & Charter"
                      subtitle="AOL-to-Troop retention & fit, budgets, Feb 2028 cycle, summer camp, Den Chief bridges, and charter stewardship"
                      toolCount={8}
                      summaryPills={drawerHeaderPills.unitsDrawerPills.slice(0, 3)}
                    >
                      <PackAolRetentionMatchmakerCard
                        state={state}
                        onUpdateSeason2Wave3={(updatedS2W3) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave3Operations: updatedS2W3,
                          }))
                        }
                        onToast={showToast}
                      />

                      <SiblingDenChiefAndGearBridgeCard
                        state={state}
                        onUpdateWave8={(updatedW8) =>
                          commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                        }
                        onToast={showToast}
                      />

                      <UnitBudgetAndFeb2028RenewalCard
                        state={state}
                        onUpdateWave5={(updatedW5) =>
                          commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                        }
                        onToast={showToast}
                      />

                      <UnitOutdoorCalendarReadinessCard
                        state={state}
                        onUpdateWave6={(updatedW6) =>
                          commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                        }
                        onToast={showToast}
                      />

                      <CharteredOrgStewardshipCard
                        state={state}
                        onUpdateWave7={(updatedW7) =>
                          commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                        }
                        onToast={showToast}
                      />

                      <UnitsHubTab
                        controlledSection="outreach"
                        hideSubNav
                        hideHero
                        hideStackedExtras
                        units={state.units}
                        contacts={state.contacts}
                        recognition={state.commissionerRecognition}
                        profileOverride={state.profileOverride}
                        outreach={state.droppedYouthOutreach}
                        renewalChecklist={state.renewalBridgingChecklist}
                        onOpenContactLogger={(unitTarget, prefill) => {
                          setEditingContact(null);
                          setContactTargetUnit(unitTarget);
                          setContactPrefill(prefill ?? null);
                          setContactModalOpen(true);
                        }}
                        onUpdateUnit={(updatedUnit) =>
                          commitState((prev) => ({
                            ...prev,
                            units: prev.units.map((u) =>
                              u.id === updatedUnit.id ? updatedUnit : u
                            ),
                          }))
                        }
                        onUpdateRecognition={(updatedRec) =>
                          commitState((prev) => ({
                            ...prev,
                            commissionerRecognition: updatedRec,
                          }))
                        }
                        onToggleContactSynced={handleToggleContactSynced}
                        onMarkAllContactsSynced={handleMarkAllContactsSynced}
                        onUpdateOutreach={(updatedOutreach) =>
                          commitState((prev) => ({
                            ...prev,
                            droppedYouthOutreach: updatedOutreach,
                          }))
                        }
                        onToggleRenewalItem={(itemId) =>
                          commitState((prev) => ({
                            ...prev,
                            renewalBridgingChecklist: prev.renewalBridgingChecklist.map((item) =>
                              item.id === itemId
                                ? { ...item, completed: !item.completed }
                                : item
                            ),
                          }))
                        }
                        onAddRenewalItem={(label, dueDate) =>
                          commitState((prev) => ({
                            ...prev,
                            renewalBridgingChecklist: [
                              ...prev.renewalBridgingChecklist,
                              {
                                id: `ren-${Date.now()}`,
                                label,
                                completed: false,
                                dueDate: dueDate || undefined,
                              },
                            ],
                          }))
                        }
                        onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                        onOpenMonthlyReport={openMonthlyDistrictReport}
                        onToast={showToast}
                      />

                      <Jan1CorCutoverTriageCard
                        state={state}
                        onUpdateV430={(updatedV430) =>
                          commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
                        }
                        onToast={showToast}
                      />

                      <UnitServicePlanBuilderCard
                        state={state}
                        selectedUnitId={selectedUnitId}
                        onSelectUnitId={setSelectedUnitId}
                        onUpdateV400={(updatedV400) =>
                          commitState((prev) => ({ ...prev, platformV400: updatedV400 }))
                        }
                        onIncrementUspRecognitionCount={(unitId, count) =>
                          commitState((prev) => {
                            const rec =
                              prev.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
                            return {
                              ...prev,
                              commissionerRecognition: {
                                ...rec,
                                unitServicePlanCheckins: {
                                  ...rec.unitServicePlanCheckins,
                                  [unitId]: count,
                                },
                              },
                            };
                          })
                        }
                        onToast={showToast}
                      />
                    </CollapsibleToolsSection>
                  </div>
                )}

                {ucRollupSection === 'corps' && (
                  <div className="space-y-6">
                    <Wave3CommissionerAwardAuditCard
                      state={state}
                      onUpdateRecognition={(updatedRec) =>
                        commitState((prev) => ({
                          ...prev,
                          commissionerRecognition: updatedRec,
                        }))
                      }
                      onUpdateWave3={(updatedW3) =>
                        commitState((prev) => ({ ...prev, wave3Operations: updatedW3 }))
                      }
                      onToast={showToast}
                    />

                    <CollapsibleToolsSection
                      title="90-Day Visit Forecast, Key-3/DC Drafts, Year-End Portfolio, Cadence & UC Map"
                      subtitle="90-day 5+ contact & Feb 2028 forecast, 1-tap drafts, annual summary, Q1–Q4 checkpoints, and 44-unit UC map"
                      toolCount={6}
                    >
                      <SeasonalVisitCadenceAndFeb2028ForecastCard
                        state={state}
                        onUpdateSeason2Wave2={(updatedS2W2) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave2Operations: updatedS2W2,
                          }))
                        }
                        onToast={showToast}
                      />

                      <Key3AndDistrictOutreachDraftsCard
                        state={state}
                        onToast={showToast}
                      />

                      <CommissionerAnnualCapstoneCard
                        state={state}
                        onUpdateWave10={(updatedW10) =>
                          commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                        }
                        onToast={showToast}
                      />

                      <QuarterlyCommissionerCadenceCard
                        state={state}
                        onUpdateWave9={(updatedW9) =>
                          commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                        }
                        onToast={showToast}
                      />

                      <CommissionerCorpsCoverageAndRelayCard
                        state={state}
                        senderName={activeProfile.name}
                        onUpdateV410={(updatedV410) =>
                          commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                        }
                        onToast={showToast}
                      />

                      <VolunteerRecognitionSpotterCard
                        state={state}
                        onUpdateV410={(updatedV410) =>
                          commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                        }
                        onToast={showToast}
                      />
                    </CollapsibleToolsSection>
                  </div>
                )}

                {ucRollupSection === 'vault' && (
                  <div className="space-y-6">
                    <DriveHomeVoiceDebriefCard
                      state={state}
                      selectedUnitId={selectedUnitId}
                      onUpdateV390={(updatedV390) =>
                        commitState((prev) => ({ ...prev, flagshipV390: updatedV390 }), false)
                      }
                      onInstantSaveContacts={handleSaveContacts}
                      onOpenFullContactLogger={(unitTarget, prefill) => {
                        setContactTargetUnit(unitTarget);
                        setContactPrefill(prefill);
                        setContactModalOpen(true);
                      }}
                      onToast={showToast}
                    />

                    <CommissionerVaultAndCheckpointsCard
                      state={state}
                      privacyBlurMode={Boolean(state.privacyBlurMode)}
                      onSetPrivacyBlurMode={(locked) =>
                        commitState((prev) => ({ ...prev, privacyBlurMode: locked }), false)
                      }
                      onUpdateV400={(updatedV400) =>
                        commitState((prev) => ({ ...prev, platformV400: updatedV400 }))
                      }
                      onRestoreCheckpointState={(restored, label) => {
                        commitState(() => normalizeLegacyBoilerplate(restored));
                        showToast(`Restored checkpoint: "${label}"`);
                      }}
                      onToast={showToast}
                    />

                    <CollapsibleToolsSection
                      title="Live Visit Scratchpad, Printable Briefs, Idea Sparks & Today Cockpit"
                      subtitle="In-meeting scratchpad -> contact log, executive handouts, Dreambeans ideas, and quick launcher"
                      toolCount={4}
                    >
                      <LiveUnitVisitScratchpadCard
                        state={state}
                        onUpdateSeason2Wave1={(updatedS2W1) =>
                          commitState((prev) => ({
                            ...prev,
                            season2Wave1Operations: updatedS2W1,
                          }))
                        }
                        onSaveLoggedContact={(entry) => handleSaveContacts([entry])}
                        onToast={showToast}
                      />

                      <VisualBriefAndCommitteeSuite
                        state={state}
                        defaultCommitteeRole="district"
                        onOpenReportModal={(payload) => setQrModalPayload(payload)}
                        onToast={showToast}
                      />

                      <FieldhouseV380DreambeansDeck
                        state={state}
                        userEmail={currentUser?.email ?? null}
                        onUpdateBridge={(updatedBridge) =>
                          commitState((prev) => ({ ...prev, dreambeansBridge: updatedBridge }))
                        }
                        onNavigateBeanAction={(targetTab, unitId) => {
                          if (unitId) {
                            selectOrgWorkspace(`unit:${unitId}` as ActiveOrgSectionId);
                          } else {
                            selectPrimaryTab(targetTab);
                          }
                        }}
                        onRouteBeanToRoundtable={(bean) => {
                          commitState((prev) => ({
                            ...prev,
                            roundtable: {
                              ...prev.roundtable,
                              workshopTakeaways: `${prev.roundtable.workshopTakeaways}\n• [Idea] ${bean.title}: ${bean.body}`.trim(),
                            },
                          }));
                          selectPrimaryTab('roundtable');
                          setDistrictSubView('rt');
                          showToast('Routed spark into Frontier Roundtable Takeaways');
                        }}
                        onRouteBeanToUnitFollowUp={(bean) => {
                          const uid = selectedUnitId || 'pack-358';
                          setContactTargetUnit(uid);
                          setContactPrefill({
                            goals: `[Idea] ${bean.title}: ${bean.body}`,
                            followUp: `Share idea with unit Key 3 (${bean.title})`,
                          });
                          setContactModalOpen(true);
                        }}
                        onRouteBeanToTroop377Task={(bean) => {
                          commitState((prev) => {
                            const firstActiveIdx = prev.troopCampaigns.findIndex(
                              (c) => c.status === 'Active'
                            );
                            const idx = firstActiveIdx >= 0 ? firstActiveIdx : 0;
                            return {
                              ...prev,
                              troopCampaigns: prev.troopCampaigns.map((camp, i) =>
                                i !== idx
                                  ? camp
                                  : {
                                      ...camp,
                                      checklist: [
                                        ...camp.checklist,
                                        {
                                          id: `bean-tk-${Date.now()}`,
                                          label: bean.title,
                                          detail: bean.body,
                                          completed: false,
                                          assignee: 'Chad Geist',
                                        },
                                      ],
                                    }
                              ),
                            };
                          });
                          selectPrimaryTab('troop377');
                          setTroopSubView('fundraisers');
                          showToast('Added spark to Troop 377 campaign checklist');
                        }}
                        onToast={showToast}
                      />

                      <MissionModeCockpitCard
                        state={state}
                        onUpdateV400={(updatedV400) =>
                          commitState((prev) => ({ ...prev, platformV400: updatedV400 }), false)
                        }
                        onNavigateAction={(targetTab, domId) => {
                          selectPrimaryTab(targetTab);
                          if (domId) {
                            setJumpTargetId(`${domId}:${Date.now()}`);
                          }
                        }}
                        onOpenQuickContact={() => {
                          setContactTargetUnit(selectedUnitId || 'pack-358');
                          setContactPrefill(null);
                          setContactModalOpen(true);
                        }}
                        onOpenQrScanner={() => setQrScannerOpen(true)}
                        onToast={showToast}
                      />
                    </CollapsibleToolsSection>
                  </div>
                )}
              </div>
            ))}

          {/* ================================================================
              ROLE 2: FRONTIER DISTRICT (OLEY ROUNDTABLE, EVENTS & 44 UNITS)
              ================================================================ */}
          {activeTab === 'roundtable' && (
            <div className="space-y-6">
              <PhotoStageHero
                imageSrc={resolveStoredCoverToSrc(
                  state.customCoverPhotos?.['tab:roundtable'],
                  districtSubView === 'events' ? 'klondike-sled' : 'oley-covered-bridge'
                )}
                imageAlt="Historic red covered bridge in Oley Valley, Berks County, Pennsylvania"
                eyebrow={`2nd Wednesday · ${state.roundtable.nextMeetingDate}`}
                title={
                  districtSubView === 'events'
                    ? 'Frontier District Events'
                    : districtSubView === 'directory'
                      ? 'Frontier 44 Units'
                      : 'Frontier Roundtable'
                }
                subtitle={state.roundtable.location}
                secondarySlot={
                  <div className="flex items-center gap-2">
                    <ChangeCoverGlassPill
                      onClick={() =>
                        setCoverPickerTarget({
                          coverKey: 'tab:roundtable',
                          title: 'Frontier Roundtable',
                          fallbackPresetId: 'oley-covered-bridge',
                        })
                      }
                    />
                    <button
                      type="button"
                      onClick={() =>
                        commitState((prev) => ({
                          ...prev,
                          frontierOnlyFilter: !prev.frontierOnlyFilter,
                        }))
                      }
                      className="fh-glass-pill inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-semibold text-white"
                    >
                      {state.frontierOnlyFilter ? 'Frontier Only' : 'All Council'}
                    </button>
                  </div>
                }
              />

              <RoleSubTabBar<FrontierDistrictSubViewId>
                ariaLabel="Frontier District views"
                activeId={districtSubView}
                onSelect={setDistrictSubView}
                items={[
                  { id: 'rt', label: 'Oley Roundtable' },
                  {
                    id: 'events',
                    label: 'Events & Judge',
                    badge: state.districtActivities.filter(
                      (a) => !state.frontierOnlyFilter || a.isFrontier
                    ).length,
                  },
                  { id: 'directory', label: '44-Unit Directory', badge: 44 },
                ]}
              />

              {districtSubView === 'rt' && (
                <div className="space-y-6">
                  <FrontierRoundtableTab
                    controlledSection="cadence"
                    hideSubNav
                    hideHero
                    hideStackedExtras
                    customCoverPhotos={state.customCoverPhotos}
                    onOpenCoverPicker={setCoverPickerTarget}
                    frontierOnly={state.frontierOnlyFilter}
                    privacyBlurMode={Boolean(state.privacyBlurMode)}
                    onToggleFrontierOnly={() =>
                      commitState((prev) => ({
                        ...prev,
                        frontierOnlyFilter: !prev.frontierOnlyFilter,
                      }))
                    }
                    units={state.units}
                    contacts={state.contacts}
                    milestones={state.milestones}
                    onAddMilestone={(ms) => {
                      commitState((prev) => ({
                        ...prev,
                        milestones: [...prev.milestones.filter((m) => m.id !== ms.id), ms].sort(
                          (a, b) => a.date.localeCompare(b.date)
                        ),
                      }));
                      showToast(`Added "${ms.title}" (${ms.date}) to schedule`);
                    }}
                    fieldCommandV360={state.fieldCommandV360}
                    onUpdateFieldCommandV360={(updatedV360) =>
                      commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                    }
                    fieldOpsV370={state.fieldOpsV370}
                    onUpdateFieldOpsV370={(updatedV370) =>
                      commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }))
                    }
                    jumpTargetId={jumpTargetId}
                    onBatchSaveContacts={handleSaveContacts}
                    roundtable={state.roundtable}
                    activities={state.districtActivities}
                    stationJudge={state.stationJudge}
                    onUpdateRoundtable={(updatedRt) =>
                      commitState((prev) => ({ ...prev, roundtable: updatedRt }))
                    }
                    onUpdateActivity={(updatedAct) =>
                      commitState((prev) => ({
                        ...prev,
                        districtActivities: prev.districtActivities.map((a) =>
                          a.id === updatedAct.id ? updatedAct : a
                        ),
                      }))
                    }
                    onAddActivity={(createdAct) =>
                      commitState((prev) => ({
                        ...prev,
                        districtActivities: [createdAct, ...prev.districtActivities],
                      }))
                    }
                    onUpdateStationJudge={(updatedStationJudge) =>
                      commitState((prev) => ({
                        ...prev,
                        stationJudge: updatedStationJudge,
                      }))
                    }
                    onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                    onOpenQrScanner={() => setQrScannerOpen(true)}
                    onOpenMonthlyReport={openMonthlyDistrictReport}
                    onToast={showToast}
                  />

                  <RtRollCallToMyScoutingBridgeCard
                    state={state}
                    onUpdateV410={(updatedV410) =>
                      commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                    }
                    onBatchSaveContacts={handleSaveContacts}
                    onOpenMyScoutingQueue={() => setMyScoutingQueueOpen(true)}
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="12-Mo Breakout Library & Table Prompts, 44-Unit UC Map, School Flyers & QR"
                    subtitle="Grouped into 3 focused tabs: Breakout Library/Promo & Flyers, 44-Unit Streaks & Themes, and DC Huddle, Coverage & QR"
                    toolCount={16}
                    preferredCategoryId={activeSeasonalLens.meta.preferredRtCategoryId}
                    summaryPills={drawerHeaderPills.rtDrawerPills}
                    categories={[
                      {
                        id: 'clinics',
                        label: '12-Mo Library, Table Prompts & Flyers',
                        childIndices: [15, 0, 1, 6, 7, 8, 13],
                      },
                      {
                        id: 'attendance',
                        label: '44-Unit Streaks & Themes',
                        childIndices: [2, 3, 4, 9],
                      },
                      {
                        id: 'huddle',
                        label: 'DC Huddle, 44-Unit UC Map & QR',
                        childIndices: [5, 10, 11, 12, 14],
                      },
                    ]}
                  >
                    <RtOutdoorPromoAndCamporeeRegistrationCard
                      state={state}
                      onUpdateSeason2Wave4={(updatedS2W4) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave4Operations: updatedS2W4,
                        }))
                      }
                      onToast={showToast}
                    />

                    <RtCubBreakoutClinicPlannerCard
                      state={state}
                      onUpdateSeason2Wave3={(updatedS2W3) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave3Operations: updatedS2W3,
                        }))
                      }
                      onToast={showToast}
                    />

                    <FrontierDistrictMomentumForecastCard
                      state={state}
                      onUpdateSeason2Wave2={(updatedS2W2) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave2Operations: updatedS2W2,
                        }))
                      }
                      onToast={showToast}
                    />

                    <RtSignInPosterAndStreakTrackerCard
                      state={state}
                      onUpdateSeason2Wave1={(updatedS2W1) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave1Operations: updatedS2W1,
                        }))
                      }
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onToast={showToast}
                    />

                    <RtAnnualThemeCalendarCard
                      state={state}
                      onUpdateWave10={(updatedW10) =>
                        commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                      }
                      onToast={showToast}
                    />

                    <DcHuddleActionTrackerCard
                      state={state}
                      onUpdateWave7={(updatedW7) =>
                        commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                      }
                      onToast={showToast}
                    />

                    <RtGuestSpeakerAndHospitalityCard
                      state={state}
                      onUpdateWave8={(updatedW8) =>
                        commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                      }
                      onToast={showToast}
                    />

                    <RoundtableTakeHomePacketCard
                      state={state}
                      onUpdateWave5={(updatedW5) =>
                        commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                      }
                      onToast={showToast}
                    />

                    <RoundtableBreakoutRunOfShowCard
                      state={state}
                      onUpdateWave6={(updatedW6) =>
                        commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                      }
                      onToast={showToast}
                    />

                    <Wave4PostRtRecapAndMissingOutreachCard state={state} onToast={showToast} />

                    <HybridRoundtableProducerCard
                      state={state}
                      onUpdateV410={(updatedV410) =>
                        commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                      }
                      onToast={showToast}
                    />

                    <RtLiveTopicPollAndIcsCard
                      state={state}
                      onUpdateV430={(updatedV430) =>
                        commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
                      }
                      onUpdateV410={(updatedV410) =>
                        commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                      }
                      onToast={showToast}
                    />

                    <OfflineQrFieldhouseBeamCard
                      state={state}
                      onImportStationPacket={handleImportScannedStation}
                      onToast={showToast}
                    />

                    <DistrictCommunityFlyerMatrixCard
                      state={state}
                      onUpdateSeason2Wave6={(updatedS2W6) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave6Operations: updatedS2W6,
                        }))
                      }
                      onToast={showToast}
                    />

                    <DistrictCommissionerCoverageAndAwardsCard
                      state={state}
                      onUpdateSeason2Wave8={(updatedS2W8) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave8Operations: updatedS2W8,
                        }))
                      }
                      onToast={showToast}
                    />

                    <OleyRtInteractiveBreakoutsAndLibraryCard
                      state={state}
                      onUpdateSeason2Wave11={(updatedS2W11) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave11Operations: updatedS2W11,
                        }))
                      }
                      onUpdateSeason2Wave12={(updatedS2W12) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave12Operations: updatedS2W12,
                        }))
                      }
                      onUpdateSeason2Wave13={(updatedS2W13) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave13Operations: updatedS2W13,
                        }))
                      }
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}

              {districtSubView === 'events' && (
                <div className="space-y-6">
                  <FrontierRoundtableTab
                    controlledSection="activities"
                    hideSubNav
                    hideHero
                    hideStackedExtras
                    customCoverPhotos={state.customCoverPhotos}
                    onOpenCoverPicker={setCoverPickerTarget}
                    frontierOnly={state.frontierOnlyFilter}
                    privacyBlurMode={Boolean(state.privacyBlurMode)}
                    onToggleFrontierOnly={() =>
                      commitState((prev) => ({
                        ...prev,
                        frontierOnlyFilter: !prev.frontierOnlyFilter,
                      }))
                    }
                    units={state.units}
                    contacts={state.contacts}
                    milestones={state.milestones}
                    fieldCommandV360={state.fieldCommandV360}
                    onUpdateFieldCommandV360={(updatedV360) =>
                      commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                    }
                    fieldOpsV370={state.fieldOpsV370}
                    onUpdateFieldOpsV370={(updatedV370) =>
                      commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }))
                    }
                    jumpTargetId={jumpTargetId}
                    roundtable={state.roundtable}
                    activities={state.districtActivities}
                    stationJudge={state.stationJudge}
                    onUpdateRoundtable={(updatedRt) =>
                      commitState((prev) => ({ ...prev, roundtable: updatedRt }))
                    }
                    onUpdateActivity={(updatedAct) =>
                      commitState((prev) => ({
                        ...prev,
                        districtActivities: prev.districtActivities.map((a) =>
                          a.id === updatedAct.id ? updatedAct : a
                        ),
                      }))
                    }
                    onAddActivity={(createdAct) =>
                      commitState((prev) => ({
                        ...prev,
                        districtActivities: [createdAct, ...prev.districtActivities],
                      }))
                    }
                    onUpdateStationJudge={(updatedStationJudge) =>
                      commitState((prev) => ({
                        ...prev,
                        stationJudge: updatedStationJudge,
                      }))
                    }
                    onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                    onOpenQrScanner={() => setQrScannerOpen(true)}
                    onOpenMonthlyReport={openMonthlyDistrictReport}
                    onToast={showToast}
                  />

                  <Wave4KlondikeLeaderboardAndCertsCard
                    state={state}
                    onUpdateWave4={(updatedW4) =>
                      commitState((prev) => ({ ...prev, wave4Operations: updatedW4 }))
                    }
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="Klondike Sleds & Windchill, Radio Relay, Cub Derby, Capacity, HQ Gate & Judge"
                    subtitle="Grouped into 3 focused tabs: Sleds/Windchill & Radio, Cub Derby & Planning, and Judge/Gear & Map"
                    toolCount={15}
                    preferredCategoryId={activeSeasonalLens.meta.preferredDistrictEventsCategoryId}
                    summaryPills={drawerHeaderPills.districtEventsDrawerPills}
                    categories={[
                      {
                        id: 'safety',
                        label: 'Sleds, Windchill & Radio',
                        childIndices: [0, 1, 4, 6, 7],
                      },
                      {
                        id: 'planning',
                        label: 'Cub Derby, Capacity & Budget',
                        childIndices: [2, 3, 8, 11, 13],
                      },
                      {
                        id: 'scoring',
                        label: 'Station Judge, Gear & Map',
                        childIndices: [5, 9, 10, 12, 14],
                      },
                    ]}
                  >
                    <KlondikeSledAndColdWeatherSafetyCard
                      state={state}
                      onUpdateSeason2Wave4={(updatedS2W4) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave4Operations: updatedS2W4,
                        }))
                      }
                      onToast={showToast}
                    />

                    <OfflineRadioAndDeadZoneRelayCard
                      state={state}
                      onUpdateSeason2Wave4={(updatedS2W4) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave4Operations: updatedS2W4,
                        }))
                      }
                      onToast={showToast}
                    />

                    <DistrictCubFamilyEventPlannerCard
                      state={state}
                      onUpdateSeason2Wave3={(updatedS2W3) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave3Operations: updatedS2W3,
                        }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventCapacityForecasterCard
                      state={state}
                      onUpdateSeason2Wave2={(updatedS2W2) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave2Operations: updatedS2W2,
                        }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventGateAndCommsCard
                      state={state}
                      onUpdateWave9={(updatedW9) =>
                        commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventGearLockerCard
                      state={state}
                      onUpdateWave10={(updatedW10) =>
                        commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventStaffSafetyCard
                      state={state}
                      onUpdateWave5={(updatedW5) =>
                        commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventSiteAndWeatherContingencyCard
                      state={state}
                      onUpdateWave6={(updatedW6) =>
                        commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventBudgetAndPatchesCard
                      state={state}
                      onUpdateWave8={(updatedW8) =>
                        commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                      }
                      onToast={showToast}
                    />

                    <DistrictEventAfterActionPlaybookCard
                      state={state}
                      onUpdateWave7={(updatedW7) =>
                        commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                      }
                      onToast={showToast}
                    />

                    <FrontierRoundtableTab
                      controlledSection="judge"
                      hideSubNav
                      hideHero
                      hideStackedExtras
                      frontierOnly={state.frontierOnlyFilter}
                      privacyBlurMode={Boolean(state.privacyBlurMode)}
                      onToggleFrontierOnly={() =>
                        commitState((prev) => ({
                          ...prev,
                          frontierOnlyFilter: !prev.frontierOnlyFilter,
                        }))
                      }
                      units={state.units}
                      contacts={state.contacts}
                      fieldCommandV360={state.fieldCommandV360}
                      onUpdateFieldCommandV360={(updatedV360) =>
                        commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                      }
                      fieldOpsV370={state.fieldOpsV370}
                      onUpdateFieldOpsV370={(updatedV370) =>
                        commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }))
                      }
                      roundtable={state.roundtable}
                      activities={state.districtActivities}
                      stationJudge={state.stationJudge}
                      onUpdateRoundtable={(updatedRt) =>
                        commitState((prev) => ({ ...prev, roundtable: updatedRt }))
                      }
                      onUpdateActivity={(updatedAct) =>
                        commitState((prev) => ({
                          ...prev,
                          districtActivities: prev.districtActivities.map((a) =>
                            a.id === updatedAct.id ? updatedAct : a
                          ),
                        }))
                      }
                      onAddActivity={(createdAct) =>
                        commitState((prev) => ({
                          ...prev,
                          districtActivities: [createdAct, ...prev.districtActivities],
                        }))
                      }
                      onUpdateStationJudge={(updatedStationJudge) =>
                        commitState((prev) => ({
                          ...prev,
                          stationJudge: updatedStationJudge,
                        }))
                      }
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onOpenQrScanner={() => setQrScannerOpen(true)}
                      onOpenMonthlyReport={openMonthlyDistrictReport}
                      onToast={showToast}
                    />

                    <Wave3FrontierEventPasteAndCrudCard
                      activities={state.districtActivities}
                      frontierOnly={state.frontierOnlyFilter}
                      onAddActivity={(createdAct) =>
                        commitState((prev) => ({
                          ...prev,
                          districtActivities: [createdAct, ...prev.districtActivities],
                        }))
                      }
                      onUpdateActivity={(updatedAct) =>
                        commitState((prev) => ({
                          ...prev,
                          districtActivities: prev.districtActivities.map((a) =>
                            a.id === updatedAct.id ? updatedAct : a
                          ),
                        }))
                      }
                      onDeleteActivity={(activityId) =>
                        commitState((prev) => ({
                          ...prev,
                          districtActivities: prev.districtActivities.filter(
                            (a) => a.id !== activityId
                          ),
                        }))
                      }
                      onAddMilestone={(ms) =>
                        commitState((prev) => ({
                          ...prev,
                          milestones: [...prev.milestones.filter((m) => m.id !== ms.id), ms].sort(
                            (a, b) => a.date.localeCompare(b.date)
                          ),
                        }))
                      }
                      onToast={showToast}
                    />

                    <MayorHqRaceControlCard
                      state={state}
                      onUpdateV400={(updatedV400) =>
                        commitState((prev) => ({ ...prev, platformV400: updatedV400 }))
                      }
                      onOpenQrScanner={() => setQrScannerOpen(true)}
                      onToast={showToast}
                    />

                    <ScoutQuestAndSpringCommandCard
                      state={state}
                      onUpdateV410={(updatedV410) =>
                        commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                      }
                      onEnsureScoutQuestActivity={(card) =>
                        commitState((prev) => {
                          if (prev.districtActivities.some((a) => a.id === card.id)) return prev;
                          return {
                            ...prev,
                            districtActivities: [card, ...prev.districtActivities],
                          };
                        })
                      }
                      onToast={showToast}
                    />

                    <OfflineHmsrTacticalMapCard
                      v390={state.flagshipV390}
                      onUpdateV390={(updatedV390) =>
                        commitState((prev) => ({ ...prev, flagshipV390: updatedV390 }))
                      }
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}

              {districtSubView === 'directory' && (
                <div className="space-y-6">
                  <Frontier44UnitMasterDirectoryCard
                    state={state}
                    onUpdateV410={(updatedV410) =>
                      commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                    }
                    onQueuePatrolForEvent={(patrolLabel) =>
                      commitState((prev) => {
                        const sj = prev.stationJudge || DEFAULT_STATION_JUDGE;
                        const existing = sj.expectedPatrols || [];
                        if (
                          existing.some(
                            (p) => p.unitAndPatrolName.toLowerCase() === patrolLabel.toLowerCase()
                          )
                        ) {
                          return prev;
                        }
                        return {
                          ...prev,
                          stationJudge: {
                            ...sj,
                            expectedPatrols: [
                              ...existing,
                              {
                                id: `disp-${Date.now()}`,
                                unitAndPatrolName: patrolLabel,
                                status: 'En Route',
                              },
                            ],
                          },
                        };
                      })
                    }
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="44-Unit Priority Triage, UC Recruiting, Recognition & Packet Bridge"
                    subtitle="District priority unit flags, UC recruiting targets, Frontiersman / DAM log, and JSON packet bridge"
                    toolCount={3}
                  >
                    <Frontier44DistrictTriageCard
                      state={state}
                      onUpdateWave9={(updatedW9) =>
                        commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                      }
                      onToast={showToast}
                    />

                    <VolunteerRecognitionSpotterCard
                      state={state}
                      onUpdateV410={(updatedV410) =>
                        commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                      }
                      onToast={showToast}
                    />

                    <CrossAppEcosystemBridgeCard
                      state={state}
                      onApplyImportedPacket={(updatedActivities, addedMilestones) => {
                        commitState((prev) => ({
                          ...prev,
                          districtActivities: updatedActivities || prev.districtActivities,
                          milestones: addedMilestones
                            ? [...prev.milestones, ...addedMilestones].sort((a, b) =>
                                a.date.localeCompare(b.date)
                              )
                            : prev.milestones,
                        }));
                      }}
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}
            </div>
          )}

          {/* ================================================================
              ROLE 3: TROOP 377F (OUTING SAFETY, FUNDRAISERS, HMSR & GEAR)
              ================================================================ */}
          {activeTab === 'troop377' && (
            <div className="space-y-6">
              <PhotoStageHero
                imageSrc={resolveStoredCoverToSrc(
                  state.customCoverPhotos?.['tab:troop377'],
                  troopSubView === 'hmsr'
                    ? 'hmsr-camp'
                    : troopSubView === 'fundraisers'
                      ? 'camp-coffee'
                      : troopSubView === 'gear'
                        ? 'blue-mountain-vista'
                        : 'campfire-embers'
                )}
                imageAlt="Glowing stone-ring Scout campfire with cast-iron Dutch oven at twilight"
                eyebrow="Troop 377 · Outings & Special Events"
                title={
                  troopSubView === 'hmsr'
                    ? '2027 HMSR Summer Camp'
                    : troopSubView === 'fundraisers'
                      ? 'Troop 377 Special Events'
                      : troopSubView === 'gear'
                        ? 'Trail & Quartermaster'
                        : 'Troop 377 Outings'
                }
                subtitle={state.outingCalculator.outingName}
                secondarySlot={
                  <ChangeCoverGlassPill
                    onClick={() =>
                      setCoverPickerTarget({
                        coverKey: 'tab:troop377',
                        title: 'Troop 377 Fieldhouse',
                        fallbackPresetId: 'campfire-embers',
                      })
                    }
                  />
                }
              />

              <RoleSubTabBar<CleanTroopSubViewId>
                ariaLabel="Troop 377F views"
                activeId={troopSubView}
                onSelect={setTroopSubView}
                items={[
                  { id: 'safety', label: 'Outing Safety' },
                  { id: 'fundraisers', label: 'Fundraisers' },
                  {
                    id: 'hmsr',
                    label: 'HMSR Camp',
                    badge: state.hmsrCamp.youthAttendingCount || undefined,
                  },
                  { id: 'gear', label: 'Trail & Gear' },
                ]}
              />

              {troopSubView === 'safety' && (
                <div className="space-y-6">
                  <Wave3Troop377GtssDepartureGateCard
                    state={state}
                    onUpdateWave3={(updatedW3) =>
                      commitState((prev) => ({ ...prev, wave3Operations: updatedW3 }))
                    }
                    onToast={showToast}
                  />

                  <Troop377Tab
                    controlledSection="safety"
                    hideSubNav
                    hideHero
                    hideStackedExtras
                    customCoverPhotos={state.customCoverPhotos}
                    onOpenCoverPicker={setCoverPickerTarget}
                    campaigns={state.troopCampaigns}
                    fundraiserCalculator={state.fundraiserCalculator}
                    fieldSafety={state.fieldSafety}
                    quartermasterDuty={state.quartermasterDuty}
                    trailFieldOps={state.trailFieldOps}
                    fieldCommandV360={state.fieldCommandV360}
                    fieldOpsV370={state.fieldOpsV370}
                    onUpdateFieldOpsV370={(updatedV370) =>
                      commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }))
                    }
                    jumpTargetId={jumpTargetId}
                    hmsrCamp={state.hmsrCamp}
                    calculator={state.outingCalculator}
                    onUpdateCampaign={(updatedCamp) =>
                      commitState((prev) => ({
                        ...prev,
                        troopCampaigns: prev.troopCampaigns.map((c) =>
                          c.id === updatedCamp.id ? updatedCamp : c
                        ),
                      }))
                    }
                    onAddCampaign={(createdCamp) =>
                      commitState((prev) => ({
                        ...prev,
                        troopCampaigns: [createdCamp, ...prev.troopCampaigns],
                      }))
                    }
                    onUpdateFundraiserCalculator={(updatedBoxCalc) =>
                      commitState((prev) => ({ ...prev, fundraiserCalculator: updatedBoxCalc }))
                    }
                    onUpdateFieldSafety={(updatedSafety) =>
                      commitState((prev) => ({ ...prev, fieldSafety: updatedSafety }))
                    }
                    onUpdateQuartermasterDuty={(updatedQm) =>
                      commitState((prev) => ({ ...prev, quartermasterDuty: updatedQm }))
                    }
                    onUpdateTrailFieldOps={(updatedTrailOps) =>
                      commitState((prev) => ({ ...prev, trailFieldOps: updatedTrailOps }))
                    }
                    onUpdateFieldCommandV360={(updatedV360) =>
                      commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                    }
                    onUpdateHmsrCamp={(updatedHmsr) =>
                      commitState((prev) => ({ ...prev, hmsrCamp: updatedHmsr }))
                    }
                    onUpdateCalculator={(updatedCalc) =>
                      commitState((prev) => ({ ...prev, outingCalculator: updatedCalc }))
                    }
                    onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                    onOpenQrScanner={() => setQrScannerOpen(true)}
                    onScanGearPayload={handleScanGearItem}
                    onOpenRedLantern={() => setRedLanternOpen(true)}
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="Patrol Method & ASM Matrix, Parent Outing Sheet, AHMR Binder, Service & Almanac"
                    subtitle="Youth-led PLC & ASM role matrix, shareable parent sheet, AHMR check, Good Turn hours, EAP, and budget"
                    toolCount={7}
                  >
                    <TroopPatrolMethodAndPlcCoachingCard
                      state={state}
                      defaultTroopId="troop-377"
                      showTroop377AsmMatrix={true}
                      onUpdateSeason2Wave11={(updatedS2W11) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave11Operations: updatedS2W11,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377ParentInfoSheetCard
                      state={state}
                      onUpdateSeason2Wave1={(updatedS2W1) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave1Operations: updatedS2W1,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377HealthBinderAuditCard
                      state={state}
                      onUpdateWave10={(updatedW10) =>
                        commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377ServiceAndConservationCard
                      state={state}
                      onUpdateWave7={(updatedW7) =>
                        commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                      }
                      onToast={showToast}
                    />

                    <OfflineDaylightAlmanacAndEapCard
                      state={state}
                      onUpdateV430={(updatedV430) =>
                        commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
                      }
                      onToast={showToast}
                    />

                    <OutingCostAndGrubmasterCard
                      calculator={state.outingCalculator}
                      onUpdateCalculator={(updatedCalc) =>
                        commitState((prev) => ({ ...prev, outingCalculator: updatedCalc }))
                      }
                      onToast={showToast}
                    />

                    <Troop377OutingAutopilotCard
                      state={state}
                      onUpdateQuartermaster={(updatedQm) =>
                        commitState((prev) => ({ ...prev, quartermasterDuty: updatedQm }))
                      }
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}

              {troopSubView === 'fundraisers' && (
                <div className="space-y-6">
                  <Wave3Troop377ReconciliationAndCrudCard
                    state={state}
                    onUpdateCampaign={(updatedCamp) =>
                      commitState((prev) => ({
                        ...prev,
                        troopCampaigns: prev.troopCampaigns.map((c) =>
                          c.id === updatedCamp.id ? updatedCamp : c
                        ),
                      }))
                    }
                    onDeleteCampaign={(campaignId) =>
                      commitState((prev) => ({
                        ...prev,
                        troopCampaigns: prev.troopCampaigns.filter((c) => c.id !== campaignId),
                      }))
                    }
                    onToast={showToast}
                  />

                  <Troop377Tab
                    controlledSection="fundraisers"
                    hideSubNav
                    hideHero
                    hideStackedExtras
                    customCoverPhotos={state.customCoverPhotos}
                    onOpenCoverPicker={setCoverPickerTarget}
                    campaigns={state.troopCampaigns}
                    fundraiserCalculator={state.fundraiserCalculator}
                    fieldSafety={state.fieldSafety}
                    quartermasterDuty={state.quartermasterDuty}
                    trailFieldOps={state.trailFieldOps}
                    fieldCommandV360={state.fieldCommandV360}
                    fieldOpsV370={state.fieldOpsV370}
                    hmsrCamp={state.hmsrCamp}
                    calculator={state.outingCalculator}
                    onUpdateCampaign={(updatedCamp) =>
                      commitState((prev) => ({
                        ...prev,
                        troopCampaigns: prev.troopCampaigns.map((c) =>
                          c.id === updatedCamp.id ? updatedCamp : c
                        ),
                      }))
                    }
                    onAddCampaign={(createdCamp) =>
                      commitState((prev) => ({
                        ...prev,
                        troopCampaigns: [createdCamp, ...prev.troopCampaigns],
                      }))
                    }
                    onUpdateFundraiserCalculator={(updatedBoxCalc) =>
                      commitState((prev) => ({ ...prev, fundraiserCalculator: updatedBoxCalc }))
                    }
                    onUpdateFieldSafety={(updatedSafety) =>
                      commitState((prev) => ({ ...prev, fieldSafety: updatedSafety }))
                    }
                    onUpdateQuartermasterDuty={(updatedQm) =>
                      commitState((prev) => ({ ...prev, quartermasterDuty: updatedQm }))
                    }
                    onUpdateHmsrCamp={(updatedHmsr) =>
                      commitState((prev) => ({ ...prev, hmsrCamp: updatedHmsr }))
                    }
                    onUpdateCalculator={(updatedCalc) =>
                      commitState((prev) => ({ ...prev, outingCalculator: updatedCalc }))
                    }
                    onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                    onOpenRedLantern={() => setRedLanternOpen(true)}
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="Multi-Fundraiser Yield & Form 34427, Host Gratitude, Scout Sunday & Shifts"
                    subtitle="Grouped into 2 focused tabs: Yield/Form 34427 & Shifts, and Scout Sunday, Adult Knots, CoH & Booth"
                    toolCount={11}
                    preferredCategoryId={activeSeasonalLens.meta.preferredTroopEventsCategoryId}
                    summaryPills={drawerHeaderPills.troopEventsDrawerPills}
                    categories={[
                      {
                        id: 'budget',
                        label: 'Multi-Fundraiser Yield, Form 34427 & Shifts',
                        childIndices: [10, 0, 4, 5, 6, 7],
                      },
                      {
                        id: 'recognition',
                        label: 'Scout Sunday, Adult Knots, CoH & Booth',
                        childIndices: [1, 2, 3, 8, 9],
                      },
                    ]}
                  >
                    <Troop377SeasonalRunwayForecasterCard
                      state={state}
                      onUpdateSeason2Wave2={(updatedS2W2) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave2Operations: updatedS2W2,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377CourtOfHonorPlannerCard
                      state={state}
                      onUpdateWave10={(updatedW10) =>
                        commitState((prev) => ({ ...prev, wave10Operations: updatedW10 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377StorefrontBoothCard
                      state={state}
                      onUpdateWave8={(updatedW8) =>
                        commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377SpecialEventHospitalityCard
                      state={state}
                      onUpdateWave6={(updatedW6) =>
                        commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377FundraiserSettlementCard
                      state={state}
                      onUpdateWave5={(updatedW5) =>
                        commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                      }
                      onToast={showToast}
                    />

                    <DeliveryDayTailgateDispatchCard
                      state={state}
                      onUpdateV430={(updatedV430) =>
                        commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
                      }
                      onToast={showToast}
                    />

                    <Feb8FundraiserShiftBoardCard
                      v370={state.fieldOpsV370}
                      onUpdateV370={(updatedV370: FieldOpsV370State) =>
                        commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }))
                      }
                      onToast={showToast}
                    />

                    <FundraiserCashBoxAndCeremonySuite
                      campaignTitle={
                        state.troopCampaigns[0]?.title ||
                        'Krispy Kreme & Giving Bean Winter Fundraiser'
                      }
                      v360={state.fieldCommandV360}
                      onUpdateV360={(updatedV360) =>
                        commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377CharterAppreciationAndScoutSundayCard
                      state={state}
                      onUpdateSeason2Wave6={(updatedS2W6) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave6Operations: updatedS2W6,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377AdultTrainingAndRecognitionCard
                      state={state}
                      onUpdateSeason2Wave8={(updatedS2W8) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave8Operations: updatedS2W8,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377MultiFundraiserAndSponsorStewardshipCard
                      state={state}
                      onUpdateSeason2Wave14={(updatedS2W14) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave14Operations: updatedS2W14,
                        }))
                      }
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}

              {troopSubView === 'hmsr' && (
                <div className="space-y-6">
                  <Wave4HmsrSummerCampReadinessCard
                    state={state}
                    onUpdateHmsrCamp={(updatedHmsr) =>
                      commitState((prev) => ({ ...prev, hmsrCamp: updatedHmsr }))
                    }
                    onUpdateWave4={(updatedW4) =>
                      commitState((prev) => ({ ...prev, wave4Operations: updatedW4 }))
                    }
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="HMSR Weeklong Log & 2-Deep Rotation, Campsite Duty, AOL Open House & Map"
                    subtitle="Grouped into 2 focused tabs: Campsite, AOL & Eagle and HMSR Weeklong, Rotation, Swim & Map"
                    toolCount={9}
                    preferredCategoryId={activeSeasonalLens.meta.preferredTroopHmsrCategoryId}
                    summaryPills={drawerHeaderPills.troopHmsrDrawerPills}
                    categories={[
                      {
                        id: 'campsite',
                        label: 'Campsite, AOL & Eagle',
                        childIndices: [0, 1, 2, 4],
                      },
                      {
                        id: 'hmsr',
                        label: 'HMSR Weeklong, Rotation, Swim & Map',
                        childIndices: [3, 5, 6, 7, 8],
                      },
                    ]}
                  >
                    <Troop377CampsiteDutyAndTentingCard
                      state={state}
                      onUpdateSeason2Wave4={(updatedS2W4) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave4Operations: updatedS2W4,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377AolOpenHousePlannerCard
                      state={state}
                      onUpdateSeason2Wave3={(updatedS2W3) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave3Operations: updatedS2W3,
                        }))
                      }
                      onToast={showToast}
                    />

                    <Troop377EagleWorkdaySupportCard
                      state={state}
                      onUpdateWave9={(updatedW9) =>
                        commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377HmsrSwimAndDietaryCard
                      state={state}
                      onUpdateWave8={(updatedW8) =>
                        commitState((prev) => ({ ...prev, wave8Operations: updatedW8 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377NewScoutOnboardingCard
                      state={state}
                      onUpdateWave6={(updatedW6) =>
                        commitState((prev) => ({ ...prev, wave6Operations: updatedW6 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377Tab
                      controlledSection="hmsr"
                      hideSubNav
                      hideHero
                      campaigns={state.troopCampaigns}
                      fundraiserCalculator={state.fundraiserCalculator}
                      fieldSafety={state.fieldSafety}
                      quartermasterDuty={state.quartermasterDuty}
                      trailFieldOps={state.trailFieldOps}
                      fieldCommandV360={state.fieldCommandV360}
                      onUpdateFieldCommandV360={(updatedV360) =>
                        commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                      }
                      hmsrCamp={state.hmsrCamp}
                      calculator={state.outingCalculator}
                      onUpdateCampaign={() => {}}
                      onAddCampaign={() => {}}
                      onUpdateFundraiserCalculator={() => {}}
                      onUpdateFieldSafety={() => {}}
                      onUpdateQuartermasterDuty={() => {}}
                      onUpdateHmsrCamp={(updatedHmsr) =>
                        commitState((prev) => ({ ...prev, hmsrCamp: updatedHmsr }))
                      }
                      onUpdateCalculator={() => {}}
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onOpenRedLantern={() => setRedLanternOpen(true)}
                      onToast={showToast}
                    />

                    <Troop377CrossoverAndEarlyBirdCard
                      state={state}
                      onUpdateV410={(updatedV410) =>
                        commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                      }
                      onToast={showToast}
                    />

                    <OfflineHmsrTacticalMapCard
                      v390={state.flagshipV390}
                      onUpdateV390={(updatedV390) =>
                        commitState((prev) => ({ ...prev, flagshipV390: updatedV390 }))
                      }
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onToast={showToast}
                    />

                    <Troop377HmsrWeeklongOpsCard
                      state={state}
                      onUpdateSeason2Wave7={(updatedS2W7) =>
                        commitState((prev) => ({
                          ...prev,
                          season2Wave7Operations: updatedS2W7,
                        }))
                      }
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}

              {troopSubView === 'gear' && (
                <div className="space-y-6">
                  <Troop377Tab
                    controlledSection="quartermaster"
                    hideSubNav
                    hideHero
                    campaigns={state.troopCampaigns}
                    fundraiserCalculator={state.fundraiserCalculator}
                    fieldSafety={state.fieldSafety}
                    quartermasterDuty={state.quartermasterDuty}
                    trailFieldOps={state.trailFieldOps}
                    fieldCommandV360={state.fieldCommandV360}
                    onUpdateFieldCommandV360={(updatedV360) =>
                      commitState((prev) => ({ ...prev, fieldCommandV360: updatedV360 }))
                    }
                    hmsrCamp={state.hmsrCamp}
                    calculator={state.outingCalculator}
                    onUpdateCampaign={() => {}}
                    onAddCampaign={() => {}}
                    onUpdateFundraiserCalculator={() => {}}
                    onUpdateFieldSafety={(updatedSafety) =>
                      commitState((prev) => ({ ...prev, fieldSafety: updatedSafety }))
                    }
                    onUpdateQuartermasterDuty={(updatedQm) =>
                      commitState((prev) => ({ ...prev, quartermasterDuty: updatedQm }))
                    }
                    onUpdateHmsrCamp={() => {}}
                    onUpdateCalculator={() => {}}
                    onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                    onOpenQrScanner={() => setQrScannerOpen(true)}
                    onScanGearPayload={handleScanGearItem}
                    onOpenRedLantern={() => setRedLanternOpen(true)}
                    onToast={showToast}
                  />

                  <CollapsibleToolsSection
                    title="Equipment Trailer & Hitch, Patrol Commissary, Tent Drying, Waypoints & Briefs"
                    subtitle="PA trailer pre-trip safety, patrol menus & fuel check, tent drying/repair triage, waypoints, and conferences"
                    toolCount={6}
                  >
                    <Troop377TrailerSafetyCard
                      state={state}
                      onUpdateWave9={(updatedW9) =>
                        commitState((prev) => ({ ...prev, wave9Operations: updatedW9 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377CommissaryAndFuelSafetyCard
                      state={state}
                      onUpdateWave7={(updatedW7) =>
                        commitState((prev) => ({ ...prev, wave7Operations: updatedW7 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377PostOutingGearTriageCard
                      state={state}
                      onUpdateWave5={(updatedW5) =>
                        commitState((prev) => ({ ...prev, wave5Operations: updatedW5 }))
                      }
                      onToast={showToast}
                    />

                    <Troop377Tab
                      controlledSection="trailops"
                      hideSubNav
                      hideHero
                      campaigns={state.troopCampaigns}
                      fundraiserCalculator={state.fundraiserCalculator}
                      fieldSafety={state.fieldSafety}
                      quartermasterDuty={state.quartermasterDuty}
                      trailFieldOps={state.trailFieldOps}
                      onUpdateTrailFieldOps={(updatedTrailOps) =>
                        commitState((prev) => ({ ...prev, trailFieldOps: updatedTrailOps }))
                      }
                      hmsrCamp={state.hmsrCamp}
                      calculator={state.outingCalculator}
                      onUpdateCampaign={() => {}}
                      onAddCampaign={() => {}}
                      onUpdateFundraiserCalculator={() => {}}
                      onUpdateFieldSafety={(updatedSafety) =>
                        commitState((prev) => ({ ...prev, fieldSafety: updatedSafety }))
                      }
                      onUpdateQuartermasterDuty={() => {}}
                      onUpdateHmsrCamp={() => {}}
                      onUpdateCalculator={() => {}}
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onOpenRedLantern={() => setRedLanternOpen(true)}
                      onToast={showToast}
                    />

                    <Troop377Tab
                      controlledSection="conferences"
                      hideSubNav
                      hideHero
                      campaigns={state.troopCampaigns}
                      hmsrCamp={state.hmsrCamp}
                      calculator={state.outingCalculator}
                      onUpdateCampaign={() => {}}
                      onAddCampaign={() => {}}
                      onUpdateFundraiserCalculator={() => {}}
                      onUpdateFieldSafety={() => {}}
                      onUpdateQuartermasterDuty={() => {}}
                      onUpdateHmsrCamp={() => {}}
                      onUpdateCalculator={() => {}}
                      onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                      onOpenRedLantern={() => setRedLanternOpen(true)}
                      onToast={showToast}
                    />

                    <VisualBriefAndCommitteeSuite
                      state={state}
                      defaultCommitteeRole="troop377"
                      onOpenReportModal={(payload) => setQrModalPayload(payload)}
                      onToast={showToast}
                    />
                  </CollapsibleToolsSection>
                </div>
              )}
            </div>
          )}

          {/* ================================================================
              ROLE 4: SCOUTING AMERICA 2027 POLICY & REFEREE
              ================================================================ */}
          {activeTab === 'policy2027' && (
            <div className="space-y-6">
              <RoleSubTabBar<PolicyOrgSubSectionId>
                ariaLabel="2027 Policy views"
                activeId={policyOrgSubSection}
                onSelect={setPolicyOrgSubSection}
                items={[
                  { id: 'cards', label: '2027 Policy Cards', badge: state.policies.length },
                  { id: 'simulator', label: 'Policy Referee' },
                ]}
              />

              {policyOrgSubSection === 'cards' ? (
                <Policy2027Tab
                  policies={state.policies}
                  customCoverPhotos={state.customCoverPhotos}
                  onOpenCoverPicker={setCoverPickerTarget}
                  onTogglePin={(policyId) =>
                    commitState((prev) => ({
                      ...prev,
                      policies: prev.policies.map((p) =>
                        p.id === policyId ? { ...p, pinned: !p.pinned } : p
                      ),
                    }))
                  }
                  onToast={showToast}
                />
              ) : (
                <div className="space-y-6">
                  <Wave4Jan2027AdvancementRefereeCard onToast={showToast} />
                  <Interactive2027PolicySimulatorCard onToast={showToast} />
                  <CollapsibleToolsSection
                    title="Youth POR & BOR, Lion/Tiger 1:1, Form 34427, Charter & Camp Part C Referee"
                    subtitle="Grouped into 3 focused tabs: Winter/Cub & Timeline, Overnights/Travel & Hazards, and POR/BOR, Form 34427 & Governance"
                    toolCount={13}
                    preferredCategoryId={activeSeasonalLens.meta.preferredPolicyCategoryId}
                    summaryPills={drawerHeaderPills.policyDrawerPills}
                    categories={[
                      {
                        id: 'winter-cub',
                        label: 'Winter, Cub/BALOO & Timeline',
                        childIndices: [0, 1, 2, 3],
                      },
                      {
                        id: 'camping-travel',
                        label: 'Overnights, Travel & Hazards',
                        childIndices: [5, 6, 7, 10],
                      },
                      {
                        id: 'governance',
                        label: 'POR/BOR, Form 34427, Charter & 91U',
                        childIndices: [12, 4, 8, 9, 11],
                      },
                    ]}
                  >
                    <WinterCampingAndHeaterBan2027RefereeCard onToast={showToast} />
                    <CubAndAol2027PolicyRefereeCard onToast={showToast} />
                    <Transition2027TimelineCalculatorCard onToast={showToast} />
                    <AgeAppropriate2027ActivityMatrixCard onToast={showToast} />
                    <InclusionAndRenewal2027RefereeCard onToast={showToast} />
                    <TravelAndTrek2027RefereeCard onToast={showToast} />
                    <Camping2027OvernightMatrixCard onToast={showToast} />
                    <OutdoorHazards2027RefereeCard onToast={showToast} />
                    <GovernanceAndCeremonies2027RefereeCard onToast={showToast} />
                    <FiscalAndSafeguarding2027RefereeCard onToast={showToast} />
                    <Policy2027FieldRefereeSuite onToast={showToast} />
                    <CharterCampAdultDigital2027RefereeCard onToast={showToast} />
                    <PatrolCubRtFundraising2027RefereeCard onToast={showToast} />
                  </CollapsibleToolsSection>
                </div>
              )}
            </div>
          )}
        </main>
      </div>

      {/* Actionable Toast Capsule with 1-Tap Undo */}
      {toastMessage && (
        <div
          role="status"
          className="fixed bottom-28 lg:bottom-8 left-1/2 z-50 flex max-w-md -translate-x-1/2 items-center gap-3 rounded-full px-5 py-3 text-xs font-extrabold shadow-2xl"
          style={{
            backgroundColor: 'var(--fh-surface-highest)',
            color: 'var(--fh-ink)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <span className="truncate">{toastMessage}</span>
          {canUndo && (
            <button
              type="button"
              onClick={handleUndo}
              className="inline-flex shrink-0 items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-extrabold"
              style={{
                backgroundColor: 'var(--fh-primary)',
                color: 'var(--fh-on-primary)',
              }}
            >
              <RotateCcw className="h-3 w-3" />
              Undo
            </button>
          )}
        </div>
      )}

      {/* ALLTRAILS-STYLE CLEAR 4-TAB MOBILE BOTTOM BAR (<1024px) */}
      <div
        className="fixed inset-x-0 bottom-0 z-40 lg:hidden backdrop-blur-xl"
        style={{
          backgroundColor: 'var(--fh-dock-bg)',
          borderTop: '1px solid var(--fh-outline)',
          paddingBottom: 'env(safe-area-inset-bottom, 0px)',
        }}
      >
        <nav
          aria-label="Primary Fieldhouse Tabs"
          className="mx-auto grid max-w-lg grid-cols-4 gap-1 px-2 py-1.5"
        >
          {navItems.map((tab) => {
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                id={`bottom-nav-${tab.id}`}
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  selectPrimaryTab(tab.id);
                  window.scrollTo({ top: 0, behavior: 'smooth' });
                }}
                className="flex flex-col items-center justify-center gap-1 rounded-2xl py-1.5 transition"
                style={{
                  color: active ? 'var(--fh-primary)' : 'var(--fh-ink-muted)',
                }}
              >
                <span
                  className="flex h-8 w-14 items-center justify-center rounded-full transition"
                  style={{
                    backgroundColor: active
                      ? 'color-mix(in srgb, var(--fh-primary) 16%, transparent)'
                      : 'transparent',
                  }}
                >
                  {tab.icon}
                </span>
                <span className={`text-[11px] leading-none ${active ? 'font-bold' : 'font-medium'}`}>
                  {tab.label}
                </span>
              </button>
            );
          })}
        </nav>
      </div>

      {/* Modals */}
      <GlobalFieldhouseSearchModal
        isOpen={globalSearchOpen}
        state={state}
        onClose={() => setGlobalSearchOpen(false)}
        onNavigateResult={(targetTab, targetUnitId) => {
          if (targetUnitId) {
            selectOrgWorkspace(`unit:${targetUnitId}` as ActiveOrgSectionId);
          } else {
            selectPrimaryTab(targetTab);
          }
        }}
      />

      <CommandPaletteModal
        isOpen={commandPaletteOpen}
        state={state}
        onClose={() => setCommandPaletteOpen(false)}
        onNavigateTab={selectPrimaryTab}
        onSelectUnit={(unitId) => {
          selectOrgWorkspace(`unit:${unitId}` as ActiveOrgSectionId);
        }}
        onOpenContactLogger={(target) => {
          setContactTargetUnit(target);
          setContactPrefill(null);
          setContactModalOpen(true);
        }}
        onSetFocusLens={handleSelectFocusLens}
        onTriggerThunderReset={handleTriggerThunderReset}
        onOpenRedLantern={() => setRedLanternOpen(true)}
        onOpenQrScanner={() => setQrScannerOpen(true)}
        onOpenMonthlyReport={openMonthlyDistrictReport}
      />

      <QrCameraScannerModal
        isOpen={qrScannerOpen}
        onClose={() => setQrScannerOpen(false)}
        onImportStationScores={handleImportScannedStation}
        onScanGearItem={handleScanGearItem}
        onToast={showToast}
      />

      <IcsCalendarImportModal
        isOpen={icsImportOpen}
        onClose={() => setIcsImportOpen(false)}
        onImportEvents={handleImportIcsEvents}
        onToast={showToast}
      />

      <ContactLoggerModal
        isOpen={contactModalOpen}
        initialUnitTarget={contactTargetUnit}
        initialPrefill={contactPrefill}
        editingContact={editingContact}
        units={state.units}
        onClose={() => {
          setContactModalOpen(false);
          setContactPrefill(null);
          setEditingContact(null);
        }}
        onSaveContacts={handleSaveContacts}
        onUpdateContact={handleUpdateExistingContact}
        onDeleteContact={handleDeleteExistingContact}
        onToast={showToast}
      />

      <QrAndReportModal
        payload={qrModalPayload}
        onClose={() => setQrModalPayload(null)}
        onToast={showToast}
      />

      <RedMapLanternModal
        isOpen={redLanternOpen}
        onClose={() => setRedLanternOpen(false)}
      />

      <GmailCalendarSyncModal
        isOpen={gmailCalendarSyncOpen}
        state={state}
        onApplySyncedState={(updater, summary) => {
          const prevContactIds = new Set(stateRef.current.contacts.map((c) => c.id));
          commitState(updater);
          if (auth.currentUser) {
            setTimeout(() => {
              const addedContacts = stateRef.current.contacts.filter(
                (c) => !prevContactIds.has(c.id)
              );
              addedContacts.forEach((entry) => {
                void pushContactToFirestore(entry, auth.currentUser!);
              });
            }, 60);
          }
          showToast(summary);
        }}
        onClose={() => setGmailCalendarSyncOpen(false)}
      />

      <GuidedUnitSetupModal
        isOpen={Boolean(guidedSetupUnitId)}
        units={state.units}
        initialUnitId={guidedSetupUnitId || selectedUnitId}
        onSaveUnitSetup={(updatedUnit, trustedLeadersToRemember) => {
          commitState((prev) => {
            const pw1 = resolveWave1Onboarding(prev);
            let nextTrusted = [...pw1.trustedLeaderSenders];
            for (const ldr of trustedLeadersToRemember) {
              nextTrusted = upsertTrustedLeaderSender(nextTrusted, {
                email: ldr.email,
                name: ldr.name,
                role: ldr.role,
                targetOrgId: ldr.unitId,
                defaultTarget: 'unit-contact',
              });
            }
            return {
              ...prev,
              units: prev.units.map((u) => (u.id === updatedUnit.id ? updatedUnit : u)),
              wave1Onboarding: {
                ...pw1,
                trustedLeaderSenders: nextTrusted,
              },
            };
          });
        }}
        onClose={() => setGuidedSetupUnitId(null)}
        onToast={showToast}
      />

      <UnsyncedMyScoutingQueueModal
        isOpen={myScoutingQueueOpen}
        contacts={state.contacts}
        onToggleContactSynced={handleToggleContactSynced}
        onMarkAllSynced={handleMarkAllContactsSynced}
        onClose={() => setMyScoutingQueueOpen(false)}
        onToast={showToast}
      />

      <SelectiveSectionClearModal
        isOpen={selectiveClearOpen}
        state={state}
        initialUnitId={selectiveClearUnitId}
        onExecuteSelectiveClear={handleExecuteSelectiveClear}
        onClose={() => {
          setSelectiveClearOpen(false);
          setSelectiveClearUnitId(null);
        }}
      />

      <MultiUnitBatchMetricsModal
        isOpen={batchMetricsOpen}
        units={state.units}
        onApplyUnits={(updatedUnits) =>
          commitState((prev) => ({
            ...prev,
            units: updatedUnits,
          }))
        }
        onClose={() => setBatchMetricsOpen(false)}
        onToast={showToast}
      />

      <ParkingLotPrepModal
        isOpen={Boolean(parkingLotPrepUnitId)}
        initialUnitId={parkingLotPrepUnitId || selectedUnitId}
        state={state}
        privacyBlurMode={Boolean(state.privacyBlurMode)}
        onToggleFollowUpCompleted={(contactId) =>
          commitState((prev) => ({
            ...prev,
            contacts: prev.contacts.map((c) =>
              c.id === contactId
                ? {
                    ...c,
                    followUpCompleted: !c.followUpCompleted,
                    updatedAt: new Date().toISOString(),
                  }
                : c
            ),
          }))
        }
        onStartVisitLog={(uid, prefill) => {
          setEditingContact(null);
          setContactTargetUnit(uid);
          setContactPrefill(prefill);
          setContactModalOpen(true);
        }}
        onOpenQuickUnitSetup={(uid) => setGuidedSetupUnitId(uid)}
        onClose={() => setParkingLotPrepUnitId(null)}
        onToast={showToast}
      />

      <SettingsModal
        isOpen={settingsOpen}
        state={state}
        themeMode={themeMode}
        onSelectThemeMode={(mode) => commitState((prev) => ({ ...prev, themeMode: mode }), false)}
        onUpdateProfile={(profile) =>
          commitState((prev) => ({
            ...prev,
            profileOverride: profile,
          }))
        }
        userEmail={currentUser?.email ?? null}
        authFallbackNeeded={authFallbackNeeded}
        cloudSyncBusy={cloudSyncBusy}
        lastCloudSyncIso={lastCloudSyncIso}
        onManualCloudSync={
          currentUser
            ? async (mode) => {
                await syncWithFirestoreWorkspace(currentUser, mode);
              }
            : undefined
        }
        onSignInGoogle={handleSignInGoogle}
        onSignOutGoogle={handleSignOutGoogle}
        onImportState={(imported) =>
          commitState(() => normalizeLegacyBoilerplate(imported))
        }
        onResetDemoData={() => {
          const fresh = createInitialSeedState();
          commitState(() => fresh);
          if (auth.currentUser) {
            void purgeRemoteContactsForUser(auth.currentUser);
            void pushWorkspaceToFirestore(fresh, auth.currentUser);
          }
          showToast('Cleared all data — ready for your manual entries or Gmail/Calendar sync');
        }}
        onResetCustomCoverPhotos={() => {
          commitState((prev) => ({
            ...prev,
            customCoverPhotos: {},
          }));
          showToast('Reset all custom cover photos to curated defaults');
        }}
        onOpenSelectiveClear={() => {
          setSelectiveClearUnitId(
            activeOrg.startsWith('unit:') ? activeOrg.slice(5) : selectedUnitId
          );
          setSelectiveClearOpen(true);
        }}
        onOpenMonthlyReport={() => {
          setSettingsOpen(false);
          openMonthlyDistrictReport();
        }}
        onOpenGmailCalendarSync={() => setGmailCalendarSyncOpen(true)}
        canInstallPwa={Boolean(installPromptEvent)}
        onTriggerInstallPwa={async () => {
          if (!installPromptEvent) return;
          await installPromptEvent.prompt();
          setInstallPromptEvent(null);
        }}
        onClose={() => setSettingsOpen(false)}
        onToast={showToast}
      />

      <CoverPhotoPickerModal
        target={coverPickerTarget}
        currentValue={
          coverPickerTarget ? state.customCoverPhotos?.[coverPickerTarget.coverKey] : undefined
        }
        onSelectValue={(coverKey, nextValue) => {
          commitState((prev) => {
            const nextMap = { ...(prev.customCoverPhotos || {}) };
            if (!nextValue) {
              delete nextMap[coverKey];
            } else {
              nextMap[coverKey] = nextValue;
            }
            return {
              ...prev,
              customCoverPhotos: nextMap,
            };
          });
        }}
        onClose={() => setCoverPickerTarget(null)}
        onToast={showToast}
      />
    </div>
  );
};

export default App;
