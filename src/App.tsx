import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BookOpen, Compass, Flame, Tent } from 'lucide-react';
import { onAuthStateChanged, signInWithPopup, signOut, User } from 'firebase/auth';
import {
  collection,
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
import { FieldhouseState, FieldhouseThemeMode, TabId, UnitContactEntry } from './types';
import { HeaderMilestones, triggerHaptic } from './components/HeaderMilestones';
import { UnitsHubTab } from './components/UnitsHubTab';
import { FrontierRoundtableTab } from './components/FrontierRoundtableTab';
import { Troop377Tab } from './components/Troop377Tab';
import { Policy2027Tab } from './components/Policy2027Tab';
import { ContactLoggerModal, ContactLoggerPrefill } from './components/ContactLoggerModal';
import { SettingsModal } from './components/SettingsModal';
import { QrAndReportModal, QrSheetPayload } from './components/QrAndReportModal';
import { RedMapLanternModal } from './components/FieldSafetyAndLanternModal';
import { buildMonthlyFrontierReport } from './utils/coachingAndSchedule';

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
        return parsed;
      }
    }
  } catch {
    // Fall back to pre-seeded defaults
  }
  const seeded = createInitialSeedState();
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
  const [contactModalOpen, setContactModalOpen] = useState(false);
  const [contactTargetUnit, setContactTargetUnit] = useState<string>('pack-358');
  const [contactPrefill, setContactPrefill] = useState<ContactLoggerPrefill | null>(null);
  const [qrModalPayload, setQrModalPayload] = useState<QrSheetPayload | null>(null);
  const [redLanternOpen, setRedLanternOpen] = useState(false);
  const [nativeAuthMode, setNativeAuthMode] = useState<boolean>(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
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
  const applyingRemoteRef = useRef(false);

  const themeMode: FieldhouseThemeMode = state.themeMode || 'pine';

  useEffect(() => {
    document.documentElement.dataset.theme = themeMode;
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute(
        'content',
        themeMode === 'daylight' ? '#f2f6f3' : themeMode === 'campfire' ? '#0c0907' : '#09130f'
      );
    }
  }, [themeMode]);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
  }, []);

  useEffect(() => {
    if (!toastMessage) return;
    const t = setTimeout(() => setToastMessage(null), 3200);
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
    (updater: (prev: FieldhouseState) => FieldhouseState) => {
      setState((prev) => {
        const next: FieldhouseState = {
          ...updater(prev),
          updatedAt: new Date().toISOString(),
        };
        try {
          localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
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
          if (data?.payloadJson && data?.updatedAt > stateRef.current.updatedAt) {
            try {
              const remoteState = JSON.parse(String(data.payloadJson)) as FieldhouseState;
              applyingRemoteRef.current = true;
              localStorage.setItem(STORAGE_KEY, JSON.stringify(remoteState));
              setState(remoteState);
              applyingRemoteRef.current = false;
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
                mergedMap.set(id, rc);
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
        showToast(`Cloud backup active for ${cred.user.email}`);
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
      showToast('Open in a full browser tab to complete Google Sign-In.');
    }
  };

  const handleSignOutGoogle = async () => {
    await signOut(auth);
    showToast('Signed out of cloud sync — offline local data preserved.');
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
        ? `Logged paired contact across ${entries.map((e) => e.unitName).join(' & ')}`
        : `Logged contact for ${entries[0].unitName}`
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
    showToast('Marked all contact logs as synced to my.scouting!');
  };

  const cycleThemeMode = () => {
    const order: FieldhouseThemeMode[] = ['pine', 'campfire', 'daylight'];
    const nextMode = order[(order.indexOf(themeMode) + 1) % order.length];
    commitState((prev) => ({ ...prev, themeMode: nextMode }));
    const label =
      nextMode === 'pine'
        ? 'Pine Dark Mode'
        : nextMode === 'campfire'
          ? 'Campfire Red-Light Night Mode'
          : 'Daylight Trail Mode';
    showToast(`Switched to ${label}`);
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
      subtitle: '6-Unit Commissioner Portfolio • Award of Excellence • Dropped-Youth • Roundtable',
      qrText: `Frontier Fieldhouse Report (${todayStr})\nhttps://frontier-fieldhouse.cloud.run`,
      fullText: reportMd,
    });
  }, []);

  const pixelDeepLink = currentUser
    ? `frontierfieldhouse://auth?${new URLSearchParams({
        uid: currentUser.uid,
        email: currentUser.email || '',
        name: currentUser.displayName || '',
        refreshToken: currentUser.refreshToken || '',
      }).toString()}`
    : null;

  return (
    <div className="fieldhouse-shell min-h-screen flex flex-col">
      <HeaderMilestones
        milestones={state.milestones}
        units={state.units}
        profileOverride={state.profileOverride}
        frontierOnly={state.frontierOnlyFilter}
        themeMode={themeMode}
        onCycleThemeMode={cycleThemeMode}
        onToggleFrontierOnly={() =>
          commitState((prev) => ({ ...prev, frontierOnlyFilter: !prev.frontierOnlyFilter }))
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
        onOpenMonthlyReport={openMonthlyDistrictReport}
        onOpenRedLantern={() => setRedLanternOpen(true)}
        onOpenSettings={() => setSettingsOpen(true)}
        isOnline={isOnline}
        cloudSyncedUserEmail={currentUser?.email ?? null}
      />

      {/* Spacious Android 18 Main Viewport */}
      <main className="mx-auto w-full max-w-3xl flex-1 px-4 sm:px-6 pt-5 pb-32 space-y-5">
        {/* Native Pixel App Cloud Sync Handoff Banner (?nativeAuth=1) */}
        {nativeAuthMode && (
          <section className="fieldhouse-card p-5 space-y-3 border border-amber-400/40">
            <div className="flex items-center justify-between gap-2">
              <span className="rounded-full bg-amber-500/20 px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
                Pixel App Live Cloud Sync Bridge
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
              <div className="space-y-2.5">
                <p className="text-xs leading-relaxed">
                  Sign in with your Google account below to link live two-way Firestore sync with
                  your installed <strong>Frontier Fieldhouse Pixel App</strong>.
                </p>
                <button
                  type="button"
                  onClick={handleSignInGoogle}
                  className="fh-btn-primary inline-flex min-h-[46px] w-full items-center justify-center gap-2 px-5 text-xs"
                >
                  Sign in with Google to Link Pixel App
                </button>
              </div>
            ) : (
              <div className="space-y-2.5">
                <p className="text-xs leading-relaxed">
                  Signed in as <strong>{currentUser.email}</strong>. Tap below to return straight to
                  your Pixel app with live two-way sync enabled:
                </p>
                {pixelDeepLink && (
                  <a
                    href={pixelDeepLink}
                    className="fh-btn-primary inline-flex min-h-[46px] w-full items-center justify-center gap-2 px-5 text-xs"
                  >
                    Link &amp; Return to Frontier Fieldhouse Pixel App
                  </a>
                )}
              </div>
            )}
          </section>
        )}

        {activeTab === 'units' && (
          <UnitsHubTab
            units={state.units}
            contacts={state.contacts}
            recognition={state.commissionerRecognition}
            profileOverride={state.profileOverride}
            outreach={state.droppedYouthOutreach}
            renewalChecklist={state.renewalBridgingChecklist}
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
        )}

        {activeTab === 'roundtable' && (
          <FrontierRoundtableTab
            frontierOnly={state.frontierOnlyFilter}
            onToggleFrontierOnly={() =>
              commitState((prev) => ({ ...prev, frontierOnlyFilter: !prev.frontierOnlyFilter }))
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
            onOpenMonthlyReport={openMonthlyDistrictReport}
            onToast={showToast}
          />
        )}

        {activeTab === 'troop377' && (
          <Troop377Tab
            campaigns={state.troopCampaigns}
            fundraiserCalculator={state.fundraiserCalculator}
            fieldSafety={state.fieldSafety}
            quartermasterDuty={state.quartermasterDuty}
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
        )}

        {activeTab === 'policy2027' && (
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
        )}
      </main>

      {/* Floating Toast Capsule */}
      {toastMessage && (
        <div
          role="status"
          className="fixed bottom-24 left-1/2 z-50 w-[90%] max-w-md -translate-x-1/2 rounded-full px-5 py-3 text-center text-xs font-extrabold shadow-2xl"
          style={{
            backgroundColor: 'var(--fh-primary)',
            color: 'var(--fh-on-primary)',
          }}
        >
          {toastMessage}
        </div>
      )}

      {/* ANDROID 18 FLOATING SPATIAL CAPSULE NAVIGATION DOCK */}
      <div className="pointer-events-none fixed inset-x-0 bottom-0 z-40 flex justify-center px-4 pb-dock-safe">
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
                className={`flex h-11 items-center justify-center gap-2 rounded-full transition-all duration-200 ${
                  active ? 'fh-btn-primary px-4 shadow-sm' : 'px-3.5 hover:opacity-100 opacity-75'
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
        onSelectThemeMode={(mode) => commitState((prev) => ({ ...prev, themeMode: mode }))}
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
        onImportState={(imported) => commitState(() => imported)}
        onResetDemoData={() => {
          const fresh = createInitialSeedState();
          commitState(() => fresh);
          showToast('Reset Frontier Fieldhouse to pre-seeded demo data');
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
