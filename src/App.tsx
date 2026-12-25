import React, { useCallback, useEffect, useRef, useState } from 'react';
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
  FocusLensCockpitCard,
  QrCameraScannerModal,
} from './components/CommandPaletteAndScannerModal';
import { IcsCalendarImportModal } from './components/TrailWeatherAndIcsWidgets';
import { FieldDensityAndPinnedBar } from './components/FieldhouseV370Widgets';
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

export const App: React.FC = () => {
  const [state, setState] = useState<FieldhouseState>(() => loadLocalState());
  const [activeTab, setActiveTab] = useState<TabId>('units');
  const [selectedUnitId, setSelectedUnitId] = useState<string>('pack-358');
  const [contactModalOpen, setContactModalOpen] = useState(false);
  const [contactTargetUnit, setContactTargetUnit] = useState<string>('pack-358');
  const [contactPrefill, setContactPrefill] = useState<ContactLoggerPrefill | null>(null);
  const [qrModalPayload, setQrModalPayload] = useState<QrSheetPayload | null>(null);
  const [qrScannerOpen, setQrScannerOpen] = useState(false);
  const [icsImportOpen, setIcsImportOpen] = useState(false);
  const [commandPaletteOpen, setCommandPaletteOpen] = useState(false);
  const [redLanternOpen, setRedLanternOpen] = useState(false);
  const [nativeAuthMode, setNativeAuthMode] = useState<boolean>(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [jumpTargetId, setJumpTargetId] = useState<string | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [canUndo, setCanUndo] = useState(false);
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

  const themeMode: FieldhouseThemeMode = state.themeMode || 'pine';
  const focusLens: FocusLensId = state.focusLens || 'all';
  const viewDensity = resolveFieldOpsV370(state.fieldOpsV370).viewDensity;
  const activeProfile = resolveActiveProfile(state.profileOverride);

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
    }
  }, []);

  const pushWorkspaceToFirestore = useCallback(
    async (nextState: FieldhouseState, user: User) => {
      const wsPath = `fieldhouseWorkspaces/${user.uid}`;
      try {
        await setDoc(doc(db, 'fieldhouseWorkspaces', user.uid), {
          ownerId: user.uid,
          payloadJson: JSON.stringify(nextState),
          schemaVersion: nextState.schemaVersion || 1,
          updatedAt: nextState.updatedAt,
        });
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
      setState((prev) => {
        if (recordUndo) {
          undoStackRef.current = [prev, ...undoStackRef.current].slice(0, 8);
          setCanUndo(true);
        }
        const next: FieldhouseState = {
          ...updater(prev),
          updatedAt: new Date().toISOString(),
        };
        try {
          localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
          if (recordUndo) {
            saveSnapshotToVault(next, 'Auto-Checkpoint', 30);
          }
        } catch {
          // Ignore quota errors
        }
        if (auth.currentUser && !applyingRemoteRef.current) {
          void pushWorkspaceToFirestore(next, auth.currentUser);
        }
        return next;
      });
    },
    [pushWorkspaceToFirestore]
  );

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

  const handleUndo = useCallback(() => {
    const previous = undoStackRef.current.shift();
    if (!previous) return;
    setCanUndo(undoStackRef.current.length > 0);
    commitState(() => previous, false);
    showToast('Undid last change');
  }, [commitState, showToast]);

  // Global Keyboard Shortcuts: Cmd/Ctrl+K (Command Palette) & Cmd/Ctrl+Z (Undo)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setCommandPaletteOpen((open) => !open);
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

  // Entity-level conflict-free Firestore sync
  useEffect(() => {
    let unsubWorkspace: Unsubscribe | null = null;
    let unsubContacts: Unsubscribe | null = null;

    const unsubAuth = onAuthStateChanged(auth, (user) => {
      unsubWorkspace?.();
      unsubWorkspace = null;
      unsubContacts?.();
      unsubContacts = null;
      setCurrentUser(user);

      if (!user) return;

      const wsRef = doc(db, 'fieldhouseWorkspaces', user.uid);
      unsubWorkspace = onSnapshot(
        wsRef,
        (snap) => {
          if (!snap.exists()) {
            void pushWorkspaceToFirestore(stateRef.current, user);
            stateRef.current.contacts.forEach((c) => {
              void pushContactToFirestore(c, user);
            });
            return;
          }
          const data = snap.data();
          if (data?.payloadJson && data?.updatedAt !== stateRef.current.updatedAt) {
            try {
              const remoteState = JSON.parse(String(data.payloadJson)) as FieldhouseState;
              const merged = mergeFieldhouseStates(stateRef.current, remoteState);
              const remoteWasLegacy =
                (remoteState.schemaVersion || 1) < 2 ||
                remoteState.roundtable?.location !== merged.roundtable?.location;
              applyingRemoteRef.current = true;
              localStorage.setItem(STORAGE_KEY, JSON.stringify(merged));
              setState(merged);
              applyingRemoteRef.current = false;
              if (remoteWasLegacy) {
                void pushWorkspaceToFirestore(merged, user);
              }
            } catch {
              applyingRemoteRef.current = false;
            }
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
          const prefix = `${user.uid}_`;
          snap.forEach((d) => {
            const c = d.data();
            const localId = d.id.startsWith(prefix) ? d.id.slice(prefix.length) : d.id;
            if (LEGACY_DEMO_CONTACT_IDS.has(localId)) {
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
            const mergedMap = new Map<string, UnitContactEntry>();
            prev.contacts.forEach((c) => mergedMap.set(c.id, c));
            let changed = false;
            remoteContactsById.forEach((rc, id) => {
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
        },
        (err) => handleFirestoreError(err, OperationType.LIST, 'unitContacts')
      );
    });

    return () => {
      unsubWorkspace?.();
      unsubContacts?.();
      unsubAuth();
    };
  }, [pushWorkspaceToFirestore, pushContactToFirestore]);

  const handleSignInGoogle = async () => {
    try {
      setAuthFallbackNeeded(false);
      const cred = await signInWithPopup(auth, googleProvider);
      if (cred.user) {
        await pushWorkspaceToFirestore(stateRef.current, cred.user);
        for (const c of stateRef.current.contacts) {
          await pushContactToFirestore(c, cred.user);
        }
        showToast(`Cloud sync active (${cred.user.email})`);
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
    await signOut(auth);
    showToast('Signed out of cloud sync — local data preserved');
  };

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
    { id: 'units', label: 'My 6 Units', icon: <Compass className="h-5 w-5" /> },
    { id: 'roundtable', label: 'Frontier RT', icon: <Tent className="h-5 w-5" /> },
    { id: 'troop377', label: 'Troop 377', icon: <Flame className="h-5 w-5" /> },
    { id: 'policy2027', label: '2027 Policy', icon: <BookOpen className="h-5 w-5" /> },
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
                    setActiveTab(tab.id);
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
          focusLens={focusLens}
          onSelectFocusLens={handleSelectFocusLens}
          privacyBlurMode={Boolean(state.privacyBlurMode)}
          onTogglePrivacyBlur={() => {
            const v400 = state.platformV400;
            const hasLock = Boolean(v400?.vaultPinHash || v400?.vaultPasskeyCredentialId);
            if (state.privacyBlurMode && hasLock) {
              setActiveTab('units');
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
            setContactTargetUnit('pack-358');
            setContactPrefill(null);
            setContactModalOpen(true);
          }}
          onOpenUnitContact={(unitTarget) => {
            setContactTargetUnit(unitTarget);
            setContactPrefill(null);
            setContactModalOpen(true);
          }}
          onOpenCommandPalette={() => setCommandPaletteOpen(true)}
          onOpenMonthlyReport={openMonthlyDistrictReport}
          onOpenRedLantern={() => setRedLanternOpen(true)}
          onOpenSettings={() => setSettingsOpen(true)}
          isOnline={isOnline}
          cloudSyncedUserEmail={currentUser?.email ?? null}
        />

        <main className="mx-auto w-full max-w-6xl flex-1 px-5 sm:px-8 pt-6 pb-36 lg:pb-16 space-y-7">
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

          {/* Scroll-Away 14-Day Milestones & Tonight Radar Strip */}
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
              setContactTargetUnit(unitTarget);
              setContactPrefill(null);
              setContactModalOpen(true);
            }}
            onOpenIcsImport={() => setIcsImportOpen(true)}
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

          {/* v4.0.0 Role-Aware Mission Mode Switcher & Unified Today Cockpit */}
          <MissionModeCockpitCard
            state={state}
            onUpdateV400={(updatedV400) =>
              commitState((prev) => ({ ...prev, platformV400: updatedV400 }), false)
            }
            onNavigateAction={(targetTab, domId) => {
              setActiveTab(targetTab);
              if (domId) {
                setJumpTargetId(`${domId}:${Date.now()}`);
                setTimeout(() => {
                  document
                    .getElementById(domId)
                    ?.scrollIntoView({ behavior: 'smooth', block: 'start' });
                }, 140);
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

          {/* Context-Aware Role Focus Lens Cockpit */}
          <FocusLensCockpitCard
            lens={focusLens}
            state={state}
            onNavigateTab={setActiveTab}
            onOpenContactLogger={(target) => {
              setContactTargetUnit(target);
              setContactPrefill(null);
              setContactModalOpen(true);
            }}
            onTriggerThunderReset={handleTriggerThunderReset}
            onOpenRedLantern={() => setRedLanternOpen(true)}
            onOpenQrScanner={() => setQrScannerOpen(true)}
          />

          {/* v3.7.0 Pinned One-Thumb Shortcuts & Compact/Full Field Density Bar */}
          <FieldDensityAndPinnedBar
            v370={state.fieldOpsV370}
            activeTab={activeTab}
            onUpdateV370={(updatedV370: FieldOpsV370State) =>
              commitState((prev) => ({ ...prev, fieldOpsV370: updatedV370 }), false)
            }
            onJumpToPinnedTool={(targetTab, cardId) => {
              setActiveTab(targetTab);
              setJumpTargetId(`${cardId}:${Date.now()}`);
              setTimeout(() => {
                document.getElementById(cardId)?.scrollIntoView({
                  behavior: 'smooth',
                  block: 'start',
                });
              }, 120);
            }}
          />

          {/* v3.8.0 Morning Fieldhouse 3-Bean Deck & Two-Way Google Dreambeans Bridge */}
          <FieldhouseV380DreambeansDeck
            state={state}
            userEmail={currentUser?.email ?? null}
            onUpdateBridge={(updatedBridge) =>
              commitState((prev) => ({ ...prev, dreambeansBridge: updatedBridge }))
            }
            onNavigateBeanAction={(targetTab, unitId) => {
              setActiveTab(targetTab);
              if (unitId) setSelectedUnitId(unitId);
            }}
            onRouteBeanToRoundtable={(bean) => {
              commitState((prev) => ({
                ...prev,
                roundtable: {
                  ...prev.roundtable,
                  workshopTakeaways: `${prev.roundtable.workshopTakeaways}\n• [Dreambeans Spark] ${bean.title}: ${bean.body}`.trim(),
                },
              }));
              setActiveTab('roundtable');
              showToast('Routed Dreambeans spark into Frontier Roundtable Takeaways');
            }}
            onRouteBeanToUnitFollowUp={(bean) => {
              setActiveTab('units');
              setContactTargetUnit(selectedUnitId || 'pack-358');
              setContactPrefill({
                goals: `[Dreambeans Idea] ${bean.title}: ${bean.body}`,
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
                              label: `[Bean] ${bean.title}`,
                              detail: bean.body,
                              completed: false,
                              assignee: 'Chad Geist',
                            },
                          ],
                        }
                  ),
                };
              });
              setActiveTab('troop377');
              showToast('Added Dreambeans spark to Troop 377 campaign checklist');
            }}
            onToast={showToast}
          />

          {activeTab === 'units' && (
            <div className="space-y-7">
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

              <UnitsHubTab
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
                onOpenContactLogger={(unitTarget, prefill) => {
                  setContactTargetUnit(unitTarget);
                  setContactPrefill(prefill ?? null);
                  setContactModalOpen(true);
                }}
                onUpdateUnit={(updatedUnit) =>
                  commitState((prev) => ({
                    ...prev,
                    units: prev.units.map((u) => (u.id === updatedUnit.id ? updatedUnit : u)),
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
                  commitState((prev) => ({ ...prev, droppedYouthOutreach: updatedOutreach }))
                }
                onToggleRenewalItem={(itemId) =>
                  commitState((prev) => ({
                    ...prev,
                    renewalBridgingChecklist: prev.renewalBridgingChecklist.map((item) =>
                      item.id === itemId ? { ...item, completed: !item.completed } : item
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

              <UnitMomentumForecastCard
                state={state}
                onSelectUnit={(uid) => {
                  setSelectedUnitId(uid);
                  window.scrollTo({ top: 320, behavior: 'smooth' });
                }}
                onStartCoachingLog={(uid, recommendedMove) => {
                  setContactTargetUnit(uid);
                  setContactPrefill({
                    goals: recommendedMove,
                    followUp: 'Check progress before next Oley Roundtable',
                  });
                  setContactModalOpen(true);
                }}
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

              <Jan1CorCutoverTriageCard
                state={state}
                onUpdateV430={(updatedV430) =>
                  commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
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

              <VisualBriefAndCommitteeSuite
                state={state}
                defaultCommitteeRole="district"
                onOpenReportModal={(payload) => setQrModalPayload(payload)}
                onToast={showToast}
              />
            </div>
          )}

          {activeTab === 'roundtable' && (
            <div className="space-y-7">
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

              <FrontierRoundtableTab
                frontierOnly={state.frontierOnlyFilter}
                privacyBlurMode={Boolean(state.privacyBlurMode)}
                onToggleFrontierOnly={() =>
                  commitState((prev) => ({ ...prev, frontierOnlyFilter: !prev.frontierOnlyFilter }))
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
                  showToast(`Added "${ms.title}" (${ms.date}) to 14-day radar`);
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

              <VolunteerRecognitionSpotterCard
                state={state}
                onUpdateV410={(updatedV410) =>
                  commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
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

              <OfflineHmsrTacticalMapCard
                v390={state.flagshipV390}
                onUpdateV390={(updatedV390) =>
                  commitState((prev) => ({ ...prev, flagshipV390: updatedV390 }))
                }
                onOpenQrSheet={(payload) => setQrModalPayload(payload)}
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

              <VisualBriefAndCommitteeSuite
                state={state}
                defaultCommitteeRole="district"
                onOpenReportModal={(payload) => setQrModalPayload(payload)}
                onToast={showToast}
              />
            </div>
          )}

          {activeTab === 'troop377' && (
            <div className="space-y-7">
              <Troop377OutingAutopilotCard
                state={state}
                onUpdateQuartermaster={(updatedQm) =>
                  commitState((prev) => ({ ...prev, quartermasterDuty: updatedQm }))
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

              <OfflineDaylightAlmanacAndEapCard
                state={state}
                onUpdateV430={(updatedV430) =>
                  commitState((prev) => ({ ...prev, fieldOpsV430: updatedV430 }))
                }
                onToast={showToast}
              />

              <Troop377CrossoverAndEarlyBirdCard
                state={state}
                onUpdateV410={(updatedV410) =>
                  commitState((prev) => ({ ...prev, districtOpsV410: updatedV410 }))
                }
                onToast={showToast}
              />

              <Troop377Tab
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
                  commitState((prev) => ({
                    ...prev,
                    fundraiserCalculator: updatedBoxCalc,
                  }))
                }
                onUpdateFieldSafety={(updatedSafety) =>
                  commitState((prev) => ({
                    ...prev,
                    fieldSafety: updatedSafety,
                  }))
                }
                onUpdateQuartermasterDuty={(updatedQm) =>
                  commitState((prev) => ({
                    ...prev,
                    quartermasterDuty: updatedQm,
                  }))
                }
                onUpdateTrailFieldOps={(updatedTrailOps) =>
                  commitState((prev) => ({
                    ...prev,
                    trailFieldOps: updatedTrailOps,
                  }))
                }
                onUpdateFieldCommandV360={(updatedV360) =>
                  commitState((prev) => ({
                    ...prev,
                    fieldCommandV360: updatedV360,
                  }))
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

              <OfflineHmsrTacticalMapCard
                v390={state.flagshipV390}
                onUpdateV390={(updatedV390) =>
                  commitState((prev) => ({ ...prev, flagshipV390: updatedV390 }))
                }
                onOpenQrSheet={(payload) => setQrModalPayload(payload)}
                onToast={showToast}
              />

              <VisualBriefAndCommitteeSuite
                state={state}
                defaultCommitteeRole="troop377"
                onOpenReportModal={(payload) => setQrModalPayload(payload)}
                onToast={showToast}
              />
            </div>
          )}

          {activeTab === 'policy2027' && (
            <div className="space-y-7">
              <Interactive2027PolicySimulatorCard onToast={showToast} />

              <Policy2027FieldRefereeSuite onToast={showToast} />

              <Policy2027Tab
                policies={state.policies}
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

      {/* MOBILE FLOATING NAVIGATION DOCK (<1024px) */}
      <div className="pointer-events-none fixed inset-x-0 bottom-0 z-40 flex justify-center px-5 pb-dock-safe lg:hidden">
        <nav
          aria-label="Primary Fieldhouse Tabs"
          className="fh-floating-dock pointer-events-auto flex items-center gap-1.5 rounded-full px-2.5 py-2"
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
                  setActiveTab(tab.id);
                  window.scrollTo({ top: 0, behavior: 'smooth' });
                }}
                className={`flex h-12 items-center justify-center gap-2 rounded-full transition-all duration-200 ${
                  active ? 'fh-btn-primary px-5 shadow-sm' : 'px-4 opacity-75 hover:opacity-100'
                }`}
                style={!active ? { color: 'var(--fh-ink-muted)' } : undefined}
              >
                {tab.icon}
                {active && (
                  <span className="text-xs font-extrabold whitespace-nowrap">{tab.label}</span>
                )}
              </button>
            );
          })}
        </nav>
      </div>

      {/* Modals */}
      <CommandPaletteModal
        isOpen={commandPaletteOpen}
        state={state}
        onClose={() => setCommandPaletteOpen(false)}
        onNavigateTab={setActiveTab}
        onSelectUnit={(unitId) => {
          setSelectedUnitId(unitId);
          setActiveTab('units');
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
        units={state.units}
        onClose={() => {
          setContactModalOpen(false);
          setContactPrefill(null);
        }}
        onSaveContacts={handleSaveContacts}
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
        onSignInGoogle={handleSignInGoogle}
        onSignOutGoogle={handleSignOutGoogle}
        onImportState={(imported) =>
          commitState(() => normalizeLegacyBoilerplate(imported))
        }
        onResetDemoData={() => {
          const fresh = createInitialSeedState();
          commitState(() => fresh);
          showToast('Reset to pre-seeded data');
        }}
        onOpenMonthlyReport={() => {
          setSettingsOpen(false);
          openMonthlyDistrictReport();
        }}
        canInstallPwa={Boolean(installPromptEvent)}
        onTriggerInstallPwa={async () => {
          if (!installPromptEvent) return;
          await installPromptEvent.prompt();
          setInstallPromptEvent(null);
        }}
        onClose={() => setSettingsOpen(false)}
        onToast={showToast}
      />
    </div>
  );
};

export default App;
