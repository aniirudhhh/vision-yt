import type { SVGProps } from "react";

/**
 * VISION brand marks.
 *
 * Lucide v1 dropped brand icons, so the GitHub glyph is provided here as a
 * hand-authored SVG path. The infinity mark recreates the app's wordmark glyph.
 */

export function GithubIcon({
  className,
  ...props
}: SVGProps<SVGSVGElement>) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="currentColor"
      aria-hidden="true"
      className={className}
      {...props}
    >
      <path d="M12 .5C5.73.5.5 5.73.5 12c0 5.08 3.29 9.39 7.86 10.92.58.11.79-.25.79-.56 0-.27-.01-1.16-.02-2.1-3.2.7-3.88-1.37-3.88-1.37-.53-1.34-1.29-1.7-1.29-1.7-1.05-.72.08-.71.08-.71 1.16.08 1.77 1.19 1.77 1.19 1.03 1.77 2.7 1.26 3.36.96.1-.75.4-1.26.73-1.55-2.55-.29-5.24-1.28-5.24-5.69 0-1.26.45-2.29 1.19-3.09-.12-.29-.52-1.46.11-3.05 0 0 .97-.31 3.18 1.18a11 11 0 0 1 5.8 0c2.2-1.49 3.17-1.18 3.17-1.18.63 1.59.23 2.76.11 3.05.74.8 1.19 1.83 1.19 3.09 0 4.42-2.7 5.39-5.26 5.68.41.36.78 1.06.78 2.14 0 1.55-.01 2.8-.01 3.18 0 .31.21.68.8.56A11.52 11.52 0 0 0 23.5 12C23.5 5.73 18.27.5 12 .5Z" />
    </svg>
  );
}

export function InfinityMark({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 128 64"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <path
        d="M64 32C64 20 52 12 40 12C24 12 14 22 14 32C14 42 24 52 40 52C52 52 64 44 64 32C64 20 76 12 88 12C104 12 114 22 114 32C114 42 104 52 88 52C76 52 64 44 64 32Z"
        stroke="currentColor"
        strokeWidth="10"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
