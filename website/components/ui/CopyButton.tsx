"use client";

import { useState } from "react";
import { Check, Copy } from "lucide-react";

export function CopyButton({
  value,
  label = "Copy",
  className,
}: {
  value: string;
  label?: string;
  className?: string;
}) {
  const [copied, setCopied] = useState(false);

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(value);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1600);
    } catch {
      setCopied(false);
    }
  }

  return (
    <button
      type="button"
      onClick={handleCopy}
      aria-label={copied ? "Copied" : label}
      className={
        className ??
        "inline-flex h-8 w-8 items-center justify-center rounded-lg border border-line text-faint transition-colors hover:border-line-2 hover:text-fg"
      }
    >
      {copied ? (
        <Check className="h-3.5 w-3.5 text-fg" />
      ) : (
        <Copy className="h-3.5 w-3.5" />
      )}
    </button>
  );
}
