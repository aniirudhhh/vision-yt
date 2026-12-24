import {
  Cookie,
  Database,
  Download,
  EyeOff,
  Gauge,
  Globe,
  HardDrive,
  Hash,
  Infinity as InfinityIcon,
  Layers,
  LayoutGrid,
  ListVideo,
  Lock,
  MessageSquare,
  Music,
  Palette,
  Play,
  Radio,
  RefreshCw,
  Repeat,
  Search,
  ShieldCheck,
  SkipForward,
  SlidersHorizontal,
  Sparkles,
  Sun,
  Timer,
  Users,
  Volume2,
  WifiOff,
  Zap,
  type LucideIcon,
} from "lucide-react";

const registry = {
  Palette,
  LayoutGrid,
  Sparkles,
  SlidersHorizontal,
  Infinity: InfinityIcon,
  WifiOff,
  Play,
  Gauge,
  Layers,
  SkipForward,
  Timer,
  Volume2,
  Radio,
  Zap,
  ListVideo,
  MessageSquare,
  Music,
  Users,
  Search,
  Repeat,
  Download,
  HardDrive,
  RefreshCw,
  Sun,
  Globe,
  ShieldCheck,
  Cookies: Cookie,
  Lock,
  EyeOff,
  Hash,
  Database,
} satisfies Record<string, LucideIcon>;

export type IconName = keyof typeof registry;

export function Icon({
  name,
  className,
  strokeWidth = 1.6,
}: {
  name: string;
  className?: string;
  strokeWidth?: number;
}) {
  const Cmp = (registry as Record<string, LucideIcon>)[name] ?? Sparkles;
  return <Cmp className={className} strokeWidth={strokeWidth} aria-hidden="true" />;
}
