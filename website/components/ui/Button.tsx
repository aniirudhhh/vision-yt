import Link from "next/link";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

type Variant = "primary" | "secondary" | "ghost";
type Size = "sm" | "md" | "lg";

const variants: Record<Variant, string> = {
  primary:
    "bg-white text-ink hover:bg-white/90 border border-white/90 shadow-[0_10px_30px_-12px_rgba(255,255,255,0.35)]",
  secondary:
    "bg-white/[0.03] text-fg border border-line-2 hover:bg-white/[0.07] hover:border-white/25",
  ghost:
    "bg-transparent text-muted border border-transparent hover:text-fg hover:bg-white/[0.05]",
};

const sizes: Record<Size, string> = {
  sm: "h-9 px-4 text-[0.8125rem]",
  md: "h-11 px-5 text-sm",
  lg: "h-12 px-7 text-[0.9375rem]",
};

interface ButtonProps {
  children: ReactNode;
  href?: string;
  variant?: Variant;
  size?: Size;
  className?: string;
  iconLeft?: ReactNode;
  iconRight?: ReactNode;
  external?: boolean;
  fullWidth?: boolean;
  "aria-label"?: string;
}

export function Button({
  children,
  href,
  variant = "primary",
  size = "md",
  className,
  iconLeft,
  iconRight,
  external,
  fullWidth,
  ...rest
}: ButtonProps) {
  const classes = cn(
    "group inline-flex select-none items-center justify-center gap-2 rounded-full font-medium",
    "transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] whitespace-nowrap",
    variants[variant],
    sizes[size],
    fullWidth && "w-full",
    className,
  );

  const inner = (
    <>
      {iconLeft}
      <span>{children}</span>
      {iconRight}
    </>
  );

  if (href) {
    const isInternal = href.startsWith("/") && !external;
    if (isInternal) {
      return (
        <Link href={href} className={classes} {...rest}>
          {inner}
        </Link>
      );
    }
    return (
      <a
        href={href}
        className={classes}
        target={external ? "_blank" : undefined}
        rel={external ? "noreferrer noopener" : undefined}
        {...rest}
      >
        {inner}
      </a>
    );
  }

  return (
    <button type="button" className={classes} {...rest}>
      {inner}
    </button>
  );
}
