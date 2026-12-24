import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  Check,
  ChevronDown,
  ChevronUp,
  ClipboardPaste,
  Coffee,
  Compass,
  ExternalLink,
  Flame,
  Mail,
  RefreshCw,
  Send,
  Sparkles,
  Tent,
  Trash2,
} from 'lucide-react';
import {
  CapturedBeanItem,
  DreambeansBridgeState,
  FieldhouseState,
  TabId,
} from '../types';
import {
  brewMorningScoutingBeans,
  buildDreambeansTuningPrompt,
  buildOutboundDreambeansSignalDigest,
  createCapturedBeanFromShare,
  DREAMBEANS_PLAY_STORE_URL,
  DREAMBEANS_WEB_URL,
  resolveDreambeansBridge,
} from '../utils/v380DreambeansSuite';
import { triggerHaptic } from './HeaderMilestones';

interface FieldhouseV380DreambeansDeckProps {
  state: FieldhouseState;
  userEmail?: string | null;
  onUpdateBridge: (updated: DreambeansBridgeState) => void;
  onNavigateBeanAction: (tab: TabId, unitId?: string) => void;
  onRouteBeanToRoundtable: (bean: CapturedBeanItem) => void;
  onRouteBeanToUnitFollowUp: (bean: CapturedBeanItem) => void;
  onRouteBeanToTroop377Task: (bean: CapturedBeanItem) => void;
  onToast: (msg: string) => void;
}

export const FieldhouseV380DreambeansDeck: React.FC<FieldhouseV380DreambeansDeckProps> = ({
  state,
  userEmail,
  onUpdateBridge,
  onNavigateBeanAction,
  onRouteBeanToRoundtable,
  onRouteBeanToUnitFollowUp,
  onRouteBeanToTroop377Task,
  onToast,
}) => {
  const todayIso = new Date().toISOString().slice(0, 10);
  const bridge = resolveDreambeansBridge(state.dreambeansBridge, userEmail);
  const [showBridgeDrawer, setShowBridgeDrawer] = useState(false);
  const [manualBeanTitle, setManualBeanTitle] = useState('');
  const [manualBeanBody, setManualBeanBody] = useState('');

  const beans = useMemo(
    () => brewMorningScoutingBeans(state, todayIso),
    [state, todayIso]
  );

  const isBrewCompletedToday = bridge.lastBrewReadDate === todayIso;

  const handleCatchFromClipboard = async () => {
    triggerHaptic(8);
    try {
      const clipText = await navigator.clipboard.readText();
      if (!clipText || !clipText.trim()) {
        setShowBridgeDrawer(true);
        onToast('Clipboard is empty — paste your Dreambeans story or idea below');
        return;
      }
      const item = createCapturedBeanFromShare(
        '',
        clipText,
        '',
        'Clipboard Catch (Dreambeans)'
      );
      if (!item) return;
      onUpdateBridge({
        ...bridge,
        capturedBeans: [item, ...bridge.capturedBeans],
      });
      setShowBridgeDrawer(true);
      onToast('Caught Dreambeans idea from clipboard');
    } catch {
      setShowBridgeDrawer(true);
      onToast('Paste your Dreambeans idea into the Bean Catcher box below');
    }
  };

  const handleSendGmailSignal = () => {
    triggerHaptic(10);
    const { subject, body } = buildOutboundDreambeansSignalDigest(state, todayIso);
    const recipient = encodeURIComponent(bridge.digestRecipientEmail);
    const mailtoUrl = `mailto:${recipient}?subject=${encodeURIComponent(
      subject
    )}&body=${encodeURIComponent(body)}`;
    window.location.href = mailtoUrl;
    onToast('Opened Gmail draft with zero-PII Scouting signal for Dreambeans');
  };

  const handleCopyTuningPrompt = async () => {
    triggerHaptic(8);
    await navigator.clipboard?.writeText(buildDreambeansTuningPrompt());
    onToast('Copied Dreambeans Tuning Prompt — paste into Dreambeans feedback chat');
  };

  return (
    <section
      id="v380-dreambeans-deck"
      aria-label="Morning Fieldhouse Beans and Google Dreambeans Bridge"
      className="fieldhouse-card p-5 space-y-4"
    >
      {/* Top Bar: Finite 3-Bean Morning Brew + Two-Way Google Dreambeans Actions */}
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <span
              className="inline-flex items-center gap-1.5 text-[10px] font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-primary)' }}
            >
              <Coffee className="h-3.5 w-3.5" />
              Morning Fieldhouse Beans · Google Dreambeans Bridge
            </span>
            <span
              className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                isBrewCompletedToday
                  ? 'bg-emerald-500/20 text-emerald-300'
                  : 'bg-amber-500/20 text-amber-300'
              }`}
            >
              {isBrewCompletedToday ? 'Today’s 3-Bean Brew Complete ✓' : '3 Fresh Beans · Finite Deck'}
            </span>
            {bridge.capturedBeans.length > 0 && (
              <span className="rounded-full bg-sky-500/20 px-2 py-0.5 text-[10px] font-extrabold text-sky-300">
                {bridge.capturedBeans.length} Caught
              </span>
            )}
          </div>
          <h2 className="mt-0.5 text-base sm:text-lg font-extrabold tracking-tight">
            Freshly Brewed Scouting Stories &amp; Dreambeans Sync
          </h2>
        </div>

        <div className="flex flex-wrap items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={() => void handleCatchFromClipboard()}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-bold"
            title="Catch copied text from Google Dreambeans into Frontier Fieldhouse"
          >
            <ClipboardPaste className="h-3.5 w-3.5 text-amber-300" />
            <span>Catch Bean</span>
          </button>

          <button
            type="button"
            onClick={() => setShowBridgeDrawer((v) => !v)}
            className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold transition ${
              showBridgeDrawer ? 'fh-btn-primary' : 'fh-btn-tonal'
            }`}
          >
            <Sparkles className="h-3.5 w-3.5" />
            <span>Dreambeans Sync</span>
          </button>

          <button
            type="button"
            onClick={() =>
              onUpdateBridge({ ...bridge, deckExpanded: !bridge.deckExpanded })
            }
            aria-label={bridge.deckExpanded ? 'Collapse Morning Beans' : 'Expand Morning Beans'}
            className="fh-btn-tonal inline-flex h-8 w-8 items-center justify-center rounded-full"
          >
            {bridge.deckExpanded ? (
              <ChevronUp className="h-4 w-4" />
            ) : (
              <ChevronDown className="h-4 w-4" />
            )}
          </button>
        </div>
      </div>

      {/* Finite 3-Card Illustrated Morning Deck */}
      {bridge.deckExpanded && (
        <div className="space-y-3">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5">
            {beans.map((bean) => (
              <article
                key={bean.id}
                className="fieldhouse-subcard overflow-hidden flex flex-col justify-between border border-white/5"
              >
                <div>
                  <div className="relative h-28 w-full overflow-hidden">
                    <img
                      src={bean.imageSrc}
                      alt={bean.title}
                      className="h-full w-full object-cover"
                      loading="lazy"
                    />
                    <div className="fh-photo-scrim absolute inset-0" />
                    <span className="fh-glass-pill absolute top-2.5 left-2.5 rounded-full px-2.5 py-0.5 text-[10px] font-extrabold text-amber-200">
                      {bean.tag}
                    </span>
                  </div>

                  <div className="p-3.5 space-y-1.5">
                    <h3 className="text-sm font-extrabold leading-snug">{bean.title}</h3>
                    <p
                      className="text-xs leading-relaxed"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      {bean.story}
                    </p>
                  </div>
                </div>

                <div className="px-3.5 pb-3.5 pt-1">
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(8);
                      onNavigateBeanAction(bean.targetTab, bean.targetUnitId);
                    }}
                    className="fh-btn-tonal w-full inline-flex items-center justify-between px-3 py-2 text-xs font-extrabold"
                  >
                    <span>{bean.ctaLabel}</span>
                    <ArrowRight className="h-3.5 w-3.5 text-amber-300" />
                  </button>
                </div>
              </article>
            ))}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 text-xs pt-0.5">
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  onUpdateBridge({
                    ...bridge,
                    brewShuffleSeed: bridge.brewShuffleSeed + 1,
                    lastBrewReadDate: '',
                  });
                }}
                className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
              >
                <RefreshCw className="h-3 w-3" />
                <span>Re-Brew 3 Beans</span>
              </button>

              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onUpdateBridge({
                    ...bridge,
                    lastBrewReadDate: isBrewCompletedToday ? '' : todayIso,
                    deckExpanded: isBrewCompletedToday ? true : false,
                  });
                  if (!isBrewCompletedToday) {
                    onToast('Morning 3-Bean brew finished — collapsed until tomorrow');
                  }
                }}
                className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
              >
                <Check className="h-3 w-3 text-emerald-300" />
                <span>{isBrewCompletedToday ? 'Re-Open Today’s Brew' : 'Done Reading (Collapse)'}</span>
              </button>
            </div>

            <a
              href={DREAMBEANS_WEB_URL}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1 text-[11px] font-extrabold text-amber-300 hover:underline"
            >
              <span>Open Google Dreambeans</span>
              <ExternalLink className="h-3 w-3" />
            </a>
          </div>
        </div>
      )}

      {/* Two-Way Google Dreambeans Sync & Captured Beans Inbox Drawer */}
      {showBridgeDrawer && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 pt-2 border-t border-white/10">
          {/* LEFT: FRONTIER FIELDHOUSE -> GOOGLE DREAMBEANS (OUTBOUND SIGNAL) */}
          <div className="lg:col-span-5 fieldhouse-subcard p-4 space-y-3">
            <div>
              <span className="text-[10px] font-extrabold uppercase tracking-wider text-amber-300">
                1 · Fieldhouse → Google Dreambeans
              </span>
              <h3 className="text-sm font-extrabold">
                Feed Overnight Scouting Context (Zero Youth PII)
              </h3>
              <p className="mt-1 text-xs opacity-75">
                Dreambeans synthesizes morning stories from your connected personal Gmail &amp; Calendar. Send yourself a 1-tap Scouting signal note or paste a tuning prompt into Dreambeans chat.
              </p>
            </div>

            <label className="block space-y-1 text-xs">
              <span className="font-bold opacity-80">Personal Gmail Connected to Dreambeans</span>
              <input
                type="email"
                value={bridge.digestRecipientEmail}
                onChange={(e) =>
                  onUpdateBridge({ ...bridge, digestRecipientEmail: e.target.value })
                }
                placeholder="geisty3@gmail.com"
                className="fh-input w-full text-xs"
              />
            </label>

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={handleSendGmailSignal}
                className="fh-btn-primary flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 text-xs"
              >
                <Mail className="h-3.5 w-3.5" />
                <span>Send Gmail Signal</span>
              </button>

              <button
                type="button"
                onClick={() => void handleCopyTuningPrompt()}
                className="fh-btn-tonal flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 text-xs font-bold"
              >
                <Sparkles className="h-3.5 w-3.5 text-amber-300" />
                <span>Copy Tuning Prompt</span>
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-1 text-[11px]">
              <a
                href={DREAMBEANS_WEB_URL}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 font-bold text-amber-300 hover:underline"
              >
                <span>labs.google/dreambeans</span>
                <ExternalLink className="h-3 w-3" />
              </a>
              <a
                href={DREAMBEANS_PLAY_STORE_URL}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 opacity-75 hover:opacity-100"
              >
                <span>Android App (Google Labs)</span>
                <ExternalLink className="h-3 w-3" />
              </a>
            </div>
          </div>

          {/* RIGHT: GOOGLE DREAMBEANS -> FRONTIER FIELDHOUSE (BEAN CATCHER INBOX) */}
          <div className="lg:col-span-7 fieldhouse-subcard p-4 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <div>
                <span className="text-[10px] font-extrabold uppercase tracking-wider text-emerald-300">
                  2 · Google Dreambeans → Fieldhouse
                </span>
                <h3 className="text-sm font-extrabold">
                  Bean Catcher &amp; Pixel Share-Sheet Inbox
                </h3>
              </div>
              <button
                type="button"
                onClick={() => void handleCatchFromClipboard()}
                className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
              >
                <ClipboardPaste className="h-3 w-3" />
                <span>Paste Clipboard</span>
              </button>
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                const item = createCapturedBeanFromShare(
                  manualBeanTitle,
                  manualBeanBody,
                  '',
                  'Dreambeans Spark'
                );
                if (!item) return;
                onUpdateBridge({
                  ...bridge,
                  capturedBeans: [item, ...bridge.capturedBeans],
                });
                setManualBeanTitle('');
                setManualBeanBody('');
                onToast('Saved Dreambeans spark to Fieldhouse Inbox');
              }}
              className="space-y-2"
            >
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                <input
                  type="text"
                  value={manualBeanTitle}
                  onChange={(e) => setManualBeanTitle(e.target.value)}
                  placeholder="Bean title (optional)"
                  className="fh-input text-xs"
                />
                <input
                  type="text"
                  value={manualBeanBody}
                  onChange={(e) => setManualBeanBody(e.target.value)}
                  placeholder="Share from Pixel Share Sheet or paste a Dreambeans story idea..."
                  className="fh-input sm:col-span-2 text-xs"
                />
              </div>
              {manualBeanBody.trim() && (
                <button
                  type="submit"
                  className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs"
                >
                  <Send className="h-3 w-3" />
                  <span>Save Bean to Fieldhouse</span>
                </button>
              )}
            </form>

            {bridge.capturedBeans.length === 0 ? (
              <p className="text-xs opacity-70">
                On your Pixel 10 Pro XL, share any text or Circle-to-Search snippet to <strong>Frontier Fieldhouse</strong> (or tap <strong>Catch Bean</strong>) to turn Dreambeans stories into Roundtable breakouts, unit check-ins, or Troop 377 tasks.
              </p>
            ) : (
              <div className="space-y-2 max-h-64 overflow-y-auto pr-1">
                {bridge.capturedBeans.map((bean) => (
                  <div
                    key={bean.id}
                    className="rounded-xl bg-black/25 p-3 text-xs space-y-2 border border-white/5"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <span className="font-mono text-[10px] text-amber-300">
                          {bean.sourceLabel} · {bean.createdAt.slice(0, 10)}
                        </span>
                        <h4 className="font-extrabold truncate">{bean.title}</h4>
                      </div>
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateBridge({
                            ...bridge,
                            capturedBeans: bridge.capturedBeans.filter(
                              (b) => b.id !== bean.id
                            ),
                          })
                        }
                        aria-label="Delete captured bean"
                        className="text-rose-300 opacity-75 hover:opacity-100 p-1"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>

                    <p className="opacity-85 whitespace-pre-line line-clamp-3">{bean.body}</p>

                    <div className="flex flex-wrap items-center gap-1.5 pt-0.5">
                      <button
                        type="button"
                        onClick={() => {
                          onRouteBeanToRoundtable(bean);
                          onUpdateBridge({
                            ...bridge,
                            capturedBeans: bridge.capturedBeans.map((b) =>
                              b.id === bean.id ? { ...b, routedTo: 'roundtable' } : b
                            ),
                          });
                        }}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                      >
                        <Tent className="h-3 w-3 text-amber-300" />
                        <span>→ RT Breakout</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          onRouteBeanToUnitFollowUp(bean);
                          onUpdateBridge({
                            ...bridge,
                            capturedBeans: bridge.capturedBeans.map((b) =>
                              b.id === bean.id ? { ...b, routedTo: 'unit-followup' } : b
                            ),
                          });
                        }}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                      >
                        <Compass className="h-3 w-3 text-emerald-300" />
                        <span>→ Unit Follow-Up</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          onRouteBeanToTroop377Task(bean);
                          onUpdateBridge({
                            ...bridge,
                            capturedBeans: bridge.capturedBeans.map((b) =>
                              b.id === bean.id ? { ...b, routedTo: 'troop377' } : b
                            ),
                          });
                        }}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                      >
                        <Flame className="h-3 w-3 text-orange-300" />
                        <span>→ Troop 377 Task</span>
                      </button>

                      {bean.routedTo !== 'inbox' && (
                        <span className="ml-auto rounded-full bg-emerald-500/20 px-2 py-0.5 text-[10px] font-extrabold text-emerald-300">
                          Routed: {bean.routedTo}
                        </span>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </section>
  );
};
