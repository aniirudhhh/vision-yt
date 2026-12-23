import Image from "next/image";
import { cn } from "@/lib/utils";

/**
 * Renders an actual VISION screenshot inside a phone frame.
 * Screenshots ship with the repository at assets/*.jpg (789 × 1600).
 */
export function DeviceFrame({
  src,
  alt,
  width = 789,
  height = 1600,
  className,
  imgClassName,
  priority = false,
  sizes = "(max-width: 768px) 70vw, 320px",
}: {
  src: string;
  alt: string;
  width?: number;
  height?: number;
  className?: string;
  imgClassName?: string;
  priority?: boolean;
  sizes?: string;
}) {
  return (
    <div className={cn("device-frame", className)}>
      <div className="device-screen">
        <Image
          src={src}
          alt={alt}
          width={width}
          height={height}
          priority={priority}
          sizes={sizes}
          className={cn("h-auto w-full", imgClassName)}
        />
      </div>
    </div>
  );
}
