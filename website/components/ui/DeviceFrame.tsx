import Image from "next/image";
import { cn } from "@/lib/utils";

type DeviceFrameProps = {
  src: string;
  alt: string;
  width: number;
  height: number;
  priority?: boolean;
  className?: string;
  sizes?: string;
};

/** A minimal phone shell used to present app screenshots cinematically. */
export function DeviceFrame({
  src,
  alt,
  width,
  height,
  priority = false,
  className,
  sizes = "(max-width: 768px) 70vw, 320px",
}: DeviceFrameProps) {
  return (
    <div className={cn("device-frame", className)}>
      <div className="relative overflow-hidden rounded-[2.1rem] bg-black">
        <Image
          src={src}
          alt={alt}
          width={width}
          height={height}
          priority={priority}
          sizes={sizes}
          className="h-auto w-full object-cover"
        />
      </div>
    </div>
  );
}
