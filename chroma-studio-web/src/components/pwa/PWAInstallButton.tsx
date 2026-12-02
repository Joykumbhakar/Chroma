'use client';

import React, { useState } from 'react';
import { createPortal } from 'react-dom';
import {
  CheckCircle2,
  CloudOff,
  Download,
  HardDrive,
  Laptop,
  RefreshCw,
  Share,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Wifi,
  X,
} from 'lucide-react';
import { useOnlineStatus, usePWAInstall } from './usePWAInstall';
import {
  computeOfflineWorkspaceSummary,
  formatLastSavedLabel,
  PWA_APP_CONFIG,
} from '@/lib/studio/pwaConfig';

export interface PWAInstallButtonProps {
  screens?: Array<{ elements?: unknown[] }>;
  checkpointCount?: number;
  lastSavedAt?: number | null;
  onForceSave?: () => void;
  onExportBackup?: () => void;
  compact?: boolean;
}

export const OfflineIndicator: React.FC = () => {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div
      data-testid="pwa-offline-indicator"
      role="status"
      aria-live="polite"
      className="fixed bottom-16 left-4 z-50 flex items-center gap-2.5 rounded-xl bg-amber-500/95 backdrop-blur-md px-3.5 py-2 text-xs font-semibold text-white shadow-xl border border-amber-300/30"
    >
      <span className="h-2 w-2 rounded-full bg-white animate-pulse" />
      <CloudOff className="w-3.5 h-3.5" />
      <span>Offline Mode — Local Auto-Save & Cached Studio Active</span>
    </div>
  );
};

export const PWAInstallButton: React.FC<PWAInstallButtonProps> = ({
  screens = [],
  checkpointCount = 0,
  lastSavedAt = null,
  onForceSave,
  onExportBackup,
  compact = false,
}) => {
  const {
    isInstallable,
    isInstalled,
    isIOS,
    swRegistered,
    install,
    refreshOfflineCache,
  } = usePWAInstall();
  const isOnline = useOnlineStatus();
  const [showModal, setShowModal] = useState(false);
  const [cacheRefreshed, setCacheRefreshed] = useState(false);
  const [justSaved, setJustSaved] = useState(false);

  const summary = computeOfflineWorkspaceSummary({
    screens,
    checkpointCount,
    swRegistered,
  });

  // If already running as an installed standalone PWA, hide the install prompt button per PWA guidelines
  if (isInstalled) {
    return null;
  }

  const handlePrimaryClick = async () => {
    if (isInstallable) {
      const accepted = await install();
      if (!accepted) {
        setShowModal(true);
      }
      return;
    }
    setShowModal(true);
  };

  const handleRefreshCache = async () => {
    await refreshOfflineCache();
    setCacheRefreshed(true);
    window.setTimeout(() => setCacheRefreshed(false), 2200);
  };

  const handleManualSave = () => {
    onForceSave?.();
    setJustSaved(true);
    window.setTimeout(() => setJustSaved(false), 1800);
  };

  return (
    <>
      <button
        type="button"
        data-testid="pwa-install-button"
        data-guide-tool="pwa"
        onClick={handlePrimaryClick}
        title={
          isInstallable
            ? 'Install NexGen Design OS as a Desktop / Mobile App'
            : isIOS
            ? 'Install NexGen Design OS on iPhone / iPad'
            : 'Install App & Offline Studio Hub (PWA)'
        }
        aria-label={isIOS ? 'Install on iOS' : 'Install App'}
        className={`flex items-center gap-1.5 rounded-lg font-medium transition-all ${
          compact
            ? 'h-7 px-2.5 text-[11px]'
            : 'h-7 px-2.5 text-xs'
        } ${
          isInstallable
            ? 'bg-[#007AFF] text-white hover:bg-[#0066D6] shadow-sm'
            : 'bg-[#007AFF]/12 text-[#007AFF] dark:bg-[#0A84FF]/18 dark:text-[#409CFF] hover:bg-[#007AFF]/20 border border-[#007AFF]/25'
        }`}
      >
        <Download className="w-3.5 h-3.5 shrink-0" />
        <span className="hidden xl:inline">
          {isIOS ? 'Install on iOS' : 'Install App'}
        </span>
        <span className="xl:hidden">PWA</span>
        {!isOnline && (
          <span
            className="w-1.5 h-1.5 rounded-full bg-amber-400 animate-pulse"
            title="Offline Mode Active"
          />
        )}
      </button>

      {showModal &&
        typeof document !== 'undefined' &&
        createPortal(
          <div
            data-testid="pwa-install-modal"
            className="fixed inset-0 z-[120] flex items-center justify-center bg-black/60 backdrop-blur-sm p-4"
            onClick={() => setShowModal(false)}
          >
          <div
            className="w-full max-w-lg rounded-2xl bg-white dark:bg-[#1C1C1E] border border-black/10 dark:border-white/12 shadow-2xl overflow-hidden text-[#1D1D1F] dark:text-[#F5F5F7]"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Header */}
            <div className="flex items-center justify-between px-5 py-4 border-b border-black/8 dark:border-white/10 bg-gradient-to-r from-[#007AFF]/10 via-[#5856D6]/10 to-transparent">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#0B132B] via-[#0051D5] to-[#007AFF] flex items-center justify-center text-white font-bold text-base shadow-md border border-white/20">
                  N
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="text-sm font-semibold">
                      Install {PWA_APP_CONFIG.short_name} & Offline Hub
                    </h3>
                    <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-[10px] font-semibold bg-emerald-500/15 text-emerald-600 dark:text-emerald-400 border border-emerald-500/25">
                      <ShieldCheck className="w-3 h-3" />
                      PWA Ready
                    </span>
                  </div>
                  <p className="text-xs text-[#86868B] mt-0.5">
                    Standalone desktop & mobile app with instant offline auto-save
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setShowModal(false)}
                aria-label="Close PWA Install Dialog"
                className="w-7 h-7 rounded-lg flex items-center justify-center text-[#86868B] hover:text-[#1D1D1F] dark:hover:text-white hover:bg-black/5 dark:hover:bg-white/10 transition-colors"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="p-5 space-y-4">
              {/* Native Prompt Banner if available */}
              {isInstallable && (
                <div className="flex items-center justify-between gap-3 p-3.5 rounded-xl bg-[#007AFF]/10 border border-[#007AFF]/25">
                  <div className="flex items-center gap-2.5">
                    <Sparkles className="w-4 h-4 text-[#007AFF] shrink-0" />
                    <div className="text-xs">
                      <p className="font-semibold text-[#1D1D1F] dark:text-white">
                        One-Click Native Install Available
                      </p>
                      <p className="text-[#86868B]">
                        Launch {PWA_APP_CONFIG.short_name} in its own frameless window from your dock or home screen.
                      </p>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={install}
                    className="shrink-0 flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#007AFF] hover:bg-[#0066D6] text-white text-xs font-semibold shadow-sm transition-colors"
                  >
                    <Download className="w-3.5 h-3.5" />
                    Install Now
                  </button>
                </div>
              )}

              {/* Offline Workspace & Service Worker Status Grid */}
              <div className="grid grid-cols-2 gap-3">
                <div className="p-3 rounded-xl bg-black/[0.03] dark:bg-white/[0.04] border border-black/8 dark:border-white/10">
                  <div className="flex items-center justify-between text-xs text-[#86868B] mb-1">
                    <span className="flex items-center gap-1.5 font-medium">
                      {isOnline ? (
                        <Wifi className="w-3.5 h-3.5 text-emerald-500" />
                      ) : (
                        <CloudOff className="w-3.5 h-3.5 text-amber-500" />
                      )}
                      App Shell Cache
                    </span>
                    <span className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-emerald-500/15 text-emerald-600 dark:text-emerald-400">
                      {swRegistered ? 'Active' : 'Ready'}
                    </span>
                  </div>
                  <p className="text-xs font-semibold">
                    {isOnline ? 'Online · Network-First SW' : 'Offline Mode · Cached Shell'}
                  </p>
                  <button
                    type="button"
                    onClick={handleRefreshCache}
                    className="mt-2 inline-flex items-center gap-1 text-[11px] font-medium text-[#007AFF] hover:underline"
                  >
                    <RefreshCw className="w-3 h-3" />
                    {cacheRefreshed ? 'Offline Cache Verified ✓' : 'Verify Offline Cache'}
                  </button>
                </div>

                <div className="p-3 rounded-xl bg-black/[0.03] dark:bg-white/[0.04] border border-black/8 dark:border-white/10">
                  <div className="flex items-center justify-between text-xs text-[#86868B] mb-1">
                    <span className="flex items-center gap-1.5 font-medium">
                      <HardDrive className="w-3.5 h-3.5 text-[#007AFF]" />
                      Local Auto-Save
                    </span>
                    <span className="text-[10px] font-mono text-[#86868B]">
                      {summary.formattedSize}
                    </span>
                  </div>
                  <p className="text-xs font-semibold">
                    {summary.screenCount} Screens · {summary.layerCount} Layers
                  </p>
                  <p className="text-[11px] text-[#86868B] mt-1">
                    Last synced: {justSaved ? 'Just now ✓' : formatLastSavedLabel(lastSavedAt)}
                  </p>
                </div>
              </div>

              {/* Platform Installation Instructions */}
              <div className="space-y-2.5">
                <h4 className="text-[11px] font-semibold uppercase tracking-wider text-[#86868B]">
                  How to Install as a Standalone App
                </h4>

                <div className="p-3 rounded-xl bg-black/[0.025] dark:bg-white/[0.03] border border-black/8 dark:border-white/10 flex items-start gap-3">
                  <Laptop className="w-4 h-4 text-[#007AFF] shrink-0 mt-0.5" />
                  <div className="text-xs space-y-1">
                    <p className="font-semibold">
                      Desktop (Chrome, Edge, Arc, Brave)
                    </p>
                    <p className="text-[#86868B] leading-relaxed">
                      Click the <strong>Install {PWA_APP_CONFIG.short_name}</strong> icon on the right side of your browser address bar (or open browser menu <strong>⋮ → Cast, save, and share → Install page as app</strong>).
                    </p>
                  </div>
                </div>

                <div className="p-3 rounded-xl bg-black/[0.025] dark:bg-white/[0.03] border border-black/8 dark:border-white/10 flex items-start gap-3">
                  <Smartphone className="w-4 h-4 text-[#007AFF] shrink-0 mt-0.5" />
                  <div className="text-xs space-y-1">
                    <p className="font-semibold flex items-center gap-1.5">
                      iPhone & iPad (iOS Safari)
                      {isIOS && (
                        <span className="px-1.5 py-0.5 rounded text-[10px] bg-[#007AFF]/15 text-[#007AFF]">
                          Detected
                        </span>
                      )}
                    </p>
                    <p className="text-[#86868B] leading-relaxed">
                      1. Tap the <Share className="inline w-3.5 h-3.5 mx-0.5 text-[#007AFF]" /> <strong>Share</strong> button in the Safari toolbar.<br />
                      2. Scroll down and tap <strong>Add to Home Screen</strong> to launch full-screen with the 180×180 Apple Touch Icon.
                    </p>
                  </div>
                </div>
              </div>

              {/* Quick Offline Actions */}
              <div className="flex items-center justify-between gap-2 pt-2 border-t border-black/8 dark:border-white/10">
                <div className="flex items-center gap-2">
                  {onForceSave && (
                    <button
                      type="button"
                      onClick={handleManualSave}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-black/5 dark:bg-white/10 hover:bg-black/10 dark:hover:bg-white/15 transition-colors"
                    >
                      <CheckCircle2 className="w-3.5 h-3.5 text-emerald-500" />
                      {justSaved ? 'Saved to Device ✓' : 'Sync Offline Copy Now'}
                    </button>
                  )}
                  {onExportBackup && (
                    <button
                      type="button"
                      onClick={onExportBackup}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-black/5 dark:bg-white/10 hover:bg-black/10 dark:hover:bg-white/15 transition-colors"
                    >
                      <Download className="w-3.5 h-3.5 text-[#007AFF]" />
                      Download .oscln Backup
                    </button>
                  )}
                </div>

                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="px-4 py-1.5 rounded-lg text-xs font-semibold bg-[#007AFF] text-white hover:bg-[#0066D6] transition-colors"
                >
                  Done
                </button>
              </div>
            </div>
          </div>
          </div>,
          document.body
        )}
    </>
  );
};
