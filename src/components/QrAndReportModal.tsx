import React, { useMemo } from 'react';
import {
  ClipboardCopy,
  Download,
  ExternalLink,
  FileText,
  Printer,
  QrCode,
  Share2,
  X,
} from 'lucide-react';
import { encodeQrMatrix } from '../utils/qrCode';
import { openBrandedPdfHandout } from '../utils/v340Features';
import { triggerHaptic } from './HeaderMilestones';

export interface QrSheetPayload {
  mode: 'qr' | 'report';
  title: string;
  subtitle: string;
  qrText: string;
  fullText: string;
}

interface QrAndReportModalProps {
  payload: QrSheetPayload | null;
  onClose: () => void;
  onToast: (msg: string) => void;
}

export const QrAndReportModal: React.FC<QrAndReportModalProps> = ({
  payload,
  onClose,
  onToast,
}) => {
  const matrix = useMemo(() => {
    if (!payload) return [];
    return encodeQrMatrix(payload.qrText);
  }, [payload]);

  if (!payload) return null;

  const size = matrix.length;
  const quiet = 3;
  const viewBoxSize = size + quiet * 2;

  const handleCopy = async () => {
    triggerHaptic(8);
    try {
      await navigator.clipboard.writeText(payload.fullText);
      onToast(`Copied "${payload.title}" to clipboard!`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const handleShare = async () => {
    triggerHaptic(8);
    if (navigator.share) {
      try {
        await navigator.share({ title: payload.title, text: payload.fullText });
        return;
      } catch {
        // user dismissed share sheet
      }
    }
    await handleCopy();
  };

  const handleDownloadMarkdown = () => {
    triggerHaptic(8);
    const datePart = new Date().toISOString().slice(0, 10);
    const slug = payload.title.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 40);
    const blob = new Blob([payload.fullText], { type: 'text/markdown;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${slug}-${datePart}.md`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast('Downloaded Markdown report (.md)');
  };

  const handlePrintPdf = () => {
    triggerHaptic(8);
    const ok = openBrandedPdfHandout(
      payload.title,
      payload.subtitle,
      payload.qrText,
      payload.fullText
    );
    if (!ok) {
      onToast('Pop-up blocked — allow pop-ups to open 1-page branded PDF.');
    }
  };

  const handleOpenInGoogleDocs = async () => {
    triggerHaptic(10);
    try {
      await navigator.clipboard.writeText(payload.fullText);
      onToast('Report copied! Paste (Ctrl+V / Cmd+V) into the new Google Doc.');
    } catch {
      onToast('Opening Google Docs...');
    }
    window.open('https://docs.new', '_blank', 'noopener,noreferrer');
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 backdrop-blur-sm sm:items-center p-0 sm:p-5"
      role="dialog"
      aria-modal="true"
      aria-labelledby="qr-report-modal-title"
    >
      <div className="fieldhouse-card w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-t-[32px] sm:rounded-[32px] p-5 sm:p-7 space-y-5">
        <div
          className="flex items-start justify-between gap-3 pb-4"
          style={{ borderBottom: '1px solid var(--fh-outline)' }}
        >
          <div>
            <span
              className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              {payload.mode === 'qr' ? (
                <>
                  <QrCode className="h-3.5 w-3.5" /> Offline Tabletop QR Handoff
                </>
              ) : (
                <>
                  <FileText className="h-3.5 w-3.5" /> Monthly Frontier District Report
                </>
              )}
            </span>
            <h2 id="qr-report-modal-title" className="mt-2 text-lg sm:text-xl font-extrabold">
              {payload.title}
            </h2>
            <p className="mt-0.5 text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              {payload.subtitle}
            </p>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="fh-btn-tonal flex h-10 w-10 shrink-0 items-center justify-center"
            aria-label="Close modal"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* High-Contrast Offline Scannable QR Code */}
        <div className="flex flex-col items-center justify-center rounded-[28px] bg-white p-5 shadow-inner">
          <svg
            viewBox={`0 0 ${viewBoxSize} ${viewBoxSize}`}
            className="h-52 w-52 sm:h-56 sm:w-56"
            shapeRendering="crispEdges"
            role="img"
            aria-label={`Scannable offline QR code for ${payload.title}`}
          >
            <rect width={viewBoxSize} height={viewBoxSize} fill="#ffffff" />
            {matrix.map((row, r) =>
              row.map((cell, c) =>
                cell ? (
                  <rect
                    key={`${r}-${c}`}
                    x={c + quiet}
                    y={r + quiet}
                    width={1}
                    height={1}
                    fill="#09130f"
                  />
                ) : null
              )
            )}
          </svg>
          <p className="mt-2.5 text-center text-[11px] font-bold text-slate-700">
            100% Offline QR • Scan with any Pixel or iPhone camera (Zero cell signal needed)
          </p>
        </div>

        {/* Preview Box */}
        <div className="fieldhouse-subcard p-4">
          <pre
            className="max-h-52 overflow-y-auto whitespace-pre-wrap font-mono text-[11px] leading-relaxed"
            style={{ color: 'var(--fh-ink)' }}
          >
            {payload.fullText}
          </pre>
        </div>

        {/* Action Grid */}
        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={handleCopy}
            className="fh-btn-primary inline-flex min-h-[46px] items-center justify-center gap-1.5 px-4 text-xs"
          >
            <ClipboardCopy className="h-4 w-4" />
            Copy Text
          </button>

          <button
            type="button"
            onClick={handlePrintPdf}
            className="fh-btn-tonal inline-flex min-h-[46px] items-center justify-center gap-1.5 px-4 text-xs"
          >
            <Printer className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
            Print / 1-Page PDF
          </button>

          <button
            type="button"
            onClick={handleOpenInGoogleDocs}
            className="fh-btn-tonal inline-flex min-h-[46px] items-center justify-center gap-1.5 px-4 text-xs"
          >
            <ExternalLink className="h-4 w-4" style={{ color: 'var(--fh-secondary)' }} />
            Copy &amp; Open Google Doc
          </button>

          <div className="flex gap-2">
            <button
              type="button"
              onClick={handleDownloadMarkdown}
              className="fh-btn-tonal inline-flex flex-1 min-h-[46px] items-center justify-center gap-1.5 px-3 text-xs"
              title="Download Markdown (.md)"
            >
              <Download className="h-4 w-4" />
              .MD
            </button>
            <button
              type="button"
              onClick={handleShare}
              className="fh-btn-tonal inline-flex flex-1 min-h-[46px] items-center justify-center gap-1.5 px-3 text-xs"
              title="Native OS Share"
            >
              <Share2 className="h-4 w-4" />
              Share
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
