import { Button } from "@/components/ui/Button";

export default function NotFound() {
  return (
    <div className="container-page flex min-h-[70vh] flex-col items-center justify-center py-24 text-center">
      <span className="eyebrow">404</span>
      <h1 className="mt-4 text-4xl sm:text-5xl">This page isn&apos;t here.</h1>
      <p className="mt-4 max-w-md text-base leading-relaxed text-muted">
        The link may be broken, or the page may have moved. Head back to the home
        page to keep exploring VISION.
      </p>
      <div className="mt-8 flex flex-wrap justify-center gap-3">
        <Button href="/">Back to home</Button>
        <Button href="/download" variant="secondary">
          Download
        </Button>
      </div>
    </div>
  );
}
