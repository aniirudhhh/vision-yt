"use client";

import { usePathname } from "next/navigation";
import {
  useCallback,
  useEffect,
  useRef,
  useState,
  useSyncExternalStore,
} from "react";

const consentKey = "vision-ga-consent-v1";
const openSettingsEvent = "vision:open-analytics-settings";
const consentChangeEvent = "vision:analytics-consent-change";
const configuredId = process.env.NEXT_PUBLIC_GA_MEASUREMENT_ID?.trim() ?? "";
const measurementId = /^G-[A-Z0-9]+$/i.test(configuredId)
  ? configuredId
  : null;

type ConsentChoice = "granted" | "denied";
let memoryChoice: ConsentChoice | null = null;

declare global {
  interface Window {
    dataLayer?: unknown[][];
    gtag?: (...args: unknown[]) => void;
  }
}

function initializeGtagQueue() {
  window.dataLayer = window.dataLayer ?? [];
  window.gtag =
    window.gtag ??
    ((...args: unknown[]) => {
      window.dataLayer?.push(args);
    });
}

function subscribeToConsent(onChange: () => void) {
  window.addEventListener("storage", onChange);
  window.addEventListener(consentChangeEvent, onChange);
  return () => {
    window.removeEventListener("storage", onChange);
    window.removeEventListener(consentChangeEvent, onChange);
  };
}

function getConsentSnapshot(): ConsentChoice | null {
  try {
    const storedChoice = window.localStorage.getItem(consentKey);
    if (storedChoice === "granted" || storedChoice === "denied") {
      return storedChoice;
    }
  } catch (error) {
    console.error("Could not read the analytics preference.", error);
  }

  return memoryChoice;
}

function subscribeToHydration() {
  return () => {};
}

function getHydrationSnapshot() {
  return true;
}

function getServerHydrationSnapshot() {
  return false;
}

function AnalyticsSettingsButton() {
  if (!measurementId) return null;

  return (
    <button
      type="button"
      onClick={() => window.dispatchEvent(new Event(openSettingsEvent))}
      className="text-xs text-faint underline-offset-4 transition-colors hover:text-fg hover:underline"
    >
      Cookie settings
    </button>
  );
}

export { AnalyticsSettingsButton };

export function GoogleAnalytics() {
  const pathname = usePathname();
  const choice = useSyncExternalStore(
    subscribeToConsent,
    getConsentSnapshot,
    () => null,
  );
  const ready = useSyncExternalStore(
    subscribeToHydration,
    getHydrationSnapshot,
    getServerHydrationSnapshot,
  );
  const [settingsOpen, setSettingsOpen] = useState(false);
  const panelRef = useRef<HTMLElement>(null);
  const returnFocusRef = useRef<HTMLElement | null>(null);
  const initializedRef = useRef(false);

  const loadAnalytics = useCallback(() => {
    if (!measurementId) return;

    initializeGtagQueue();
    Object.assign(window, { [`ga-disable-${measurementId}`]: false });

    if (!initializedRef.current) {
      window.gtag?.("js", new Date());
      window.gtag?.("config", measurementId, {
        send_page_view: false,
        allow_google_signals: false,
        allow_ad_personalization_signals: false,
      });
      initializedRef.current = true;
    }

    if (document.getElementById("google-analytics")) return;

    const script = document.createElement("script");
    script.id = "google-analytics";
    script.async = true;
    script.src = `https://www.googletagmanager.com/gtag/js?id=${encodeURIComponent(measurementId)}`;
    script.onerror = () =>
      console.error("Could not load the Google Analytics script.");
    document.head.append(script);
  }, []);

  const saveChoice = useCallback((nextChoice: ConsentChoice) => {
    if (!measurementId) return;

    memoryChoice = nextChoice;
    try {
      window.localStorage.setItem(consentKey, nextChoice);
    } catch (error) {
      console.error("Could not save the analytics preference.", error);
    }

    if (nextChoice === "granted") {
      loadAnalytics();
    } else {
      Object.assign(window, { [`ga-disable-${measurementId}`]: true });
    }

    window.dispatchEvent(new Event(consentChangeEvent));
    setSettingsOpen(false);
    returnFocusRef.current?.focus();
  }, [loadAnalytics]);

  useEffect(() => {
    if (!measurementId) return;

    const openSettings = () => {
      returnFocusRef.current =
        document.activeElement instanceof HTMLElement
          ? document.activeElement
          : null;
      setSettingsOpen(true);
    };

    window.addEventListener(openSettingsEvent, openSettings);
    return () => window.removeEventListener(openSettingsEvent, openSettings);
  }, []);

  useEffect(() => {
    if (!settingsOpen) return;
    panelRef.current?.querySelector<HTMLButtonElement>("button")?.focus();
  }, [settingsOpen]);

  useEffect(() => {
    if (!measurementId || !ready || !choice) return;

    if (choice === "granted") {
      loadAnalytics();
    } else {
      Object.assign(window, { [`ga-disable-${measurementId}`]: true });
    }
  }, [choice, loadAnalytics, ready]);

  useEffect(() => {
    if (!measurementId || !ready || choice !== "granted" || !pathname) return;

    const referrer = document.referrer ? new URL(document.referrer) : null;
    window.gtag?.("event", "page_view", {
      page_path: pathname,
      page_location: `${window.location.origin}${pathname}`,
      page_referrer: referrer
        ? `${referrer.origin}${referrer.pathname}`
        : undefined,
      page_title: document.title,
    });
  }, [choice, pathname, ready]);

  useEffect(() => {
    if (!measurementId || !ready || choice !== "granted") return;

    const trackLink = (event: MouseEvent) => {
      if (!(event.target instanceof Element)) return;
      const anchor = event.target.closest<HTMLAnchorElement>("a[href]");
      if (!anchor) return;

      const destination = new URL(anchor.href, window.location.href);
      const params = {
        link_url: `${destination.origin}${destination.pathname}`,
        transport_type: "beacon",
      };

      if (destination.pathname.toLowerCase().endsWith(".apk")) {
        window.gtag?.("event", "apk_download_click", params);
      }

      if (
        destination.hostname === "github.com" &&
        destination.pathname.startsWith("/aniirudhhh/vision-yt")
      ) {
        window.gtag?.("event", "github_link_click", params);
      }
    };

    document.addEventListener("click", trackLink);
    return () => document.removeEventListener("click", trackLink);
  }, [choice, ready]);

  if (!measurementId) return null;

  const showPanel = ready && (choice === null || settingsOpen);

  return (
    <>
      {showPanel ? (
        <aside
          ref={panelRef}
          aria-label="Analytics privacy choices"
          className="fixed inset-x-4 bottom-4 z-[70] mx-auto max-w-2xl rounded-2xl border border-line-strong bg-surface p-5 shadow-soft sm:p-6"
        >
          <p className="text-sm font-semibold text-fg-strong">
            Help us improve VISION
          </p>
          <p className="mt-2 text-sm leading-relaxed text-muted">
            Google Analytics can measure page visits and clicks on APK download
            and GitHub links. Analytics stays off unless you allow it. You can
            change your choice any time in Cookie settings.
          </p>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
            <a
              href="/privacy"
              className="text-sm text-muted underline-offset-4 hover:text-fg hover:underline"
            >
              Privacy policy
            </a>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => saveChoice("denied")}
                className="rounded-full border border-line-strong px-4 py-2 text-sm text-fg transition-colors hover:bg-surface-2"
              >
                Reject analytics
              </button>
              <button
                type="button"
                onClick={() => saveChoice("granted")}
                className="rounded-full bg-fg-strong px-4 py-2 text-sm font-medium text-ink transition-colors hover:bg-fg"
              >
                Allow analytics
              </button>
            </div>
          </div>
        </aside>
      ) : null}
    </>
  );
}
