import { InfinityMark } from "@/components/ui/icons";
import { cn } from "@/lib/utils";

/**
 * The VISION wordmark: "VISI" followed by the infinity glyph that replaces "ON",
 * mirroring the app's own logo.
 */
export function Wordmark({
  className,
  showTm = true,
  markClassName,
}: {
  className?: string;
  showTm?: boolean;
  markClassName?: string;
}) {
  return (
    <span
      className={cn(
        "inline-flex items-center font-semibold tracking-[-0.03em] leading-none",
        className,
      )}
      aria-hidden="true"
    >
      <span>VISI</span>
      <InfinityMark className={cn("mx-[0.08em] h-[0.62em] w-auto", markClassName)} />
      {showTm ? (
        <span className="ml-[0.12em] self-start text-[0.34em] font-medium tracking-normal opacity-60">
          ™
        </span>
      ) : null}
    </span>
  );
}
