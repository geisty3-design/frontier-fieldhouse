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
import { ContactLoggerModal } from './components/ContactLoggerModal';
import { SettingsModal } from './components/SettingsModal';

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
    const action = params.get('action');
    if (action === 'log-contact') {
      setActiveTab('units');
      setContactTargetUnit('pack-358');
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

  return (
    <div className="fieldhouse-shell min-h-screen flex flex-col">
      <HeaderMilestones
        milestones={state.milestones}
        frontierOnly={state.frontierOnlyFilter}
        themeMode={themeMode}
        onCycleThemeMode={cycleThemeMode}
        onToggleFrontierOnly={() =>
          commitState((prev) => ({ ...prev, frontierOnlyFilter: !prev.frontierOnlyFilter }))
        }
        onOpenQuickContact={() => {
          setContactTargetUnit('pack-358');
          setContactModalOpen(true);
        }}
        onOpenSettings={() => setSettingsOpen(true)}
        isOnline={isOnline}
        cloudSyncedUserEmail={currentUser?.email ?? null}
      />

      {/* Spacious Android 18 Main Viewport */}
      <main className="mx-auto w-full max-w-3xl flex-1 px-4 sm:px-6 pt-5 pb-32">
        {activeTab === 'units' && (
          <UnitsHubTab
            units={state.units}
            contacts={state.contacts}
            outreach={state.droppedYouthOutreach}
            renewalChecklist={state.renewalBridgingChecklist}
            onOpenContactLogger={(unitTarget) => {
              setContactTargetUnit(unitTarget);
              setContactModalOpen(true);
            }}
            onUpdateUnit={(updatedUnit) =>
              commitState((prev) => ({
                ...prev,
                units: prev.units.map((u) => (u.id === updatedUnit.id ? updatedUnit : u)),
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
            onToast={showToast}
          />
        )}

        {activeTab === 'troop377' && (
          <Troop377Tab
            campaigns={state.troopCampaigns}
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
            onUpdateHmsrCamp={(updatedHmsr) =>
              commitState((prev) => ({ ...prev, hmsrCamp: updatedHmsr }))
            }
            onUpdateCalculator={(updatedCalc) =>
              commitState((prev) => ({ ...prev, outingCalculator: updatedCalc }))
            }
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
        units={state.units}
        onClose={() => setContactModalOpen(false)}
        onSaveContacts={handleSaveContacts}
        onToast={showToast}
      />

      <SettingsModal
        isOpen={settingsOpen}
        state={state}
        themeMode={themeMode}
        onSelectThemeMode={(mode) => commitState((prev) => ({ ...prev, themeMode: mode }))}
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
