# VISION Website

## Google Analytics

Google Analytics is optional. Set `NEXT_PUBLIC_GA_MEASUREMENT_ID` to the
measurement ID for your GA4 web stream. Without a valid ID, the site does not
load Google Analytics or show the analytics consent prompt.

For local development, copy `.env.example` to `.env.local` and add the ID.
The production ID is configured in the root `netlify.toml` under the production
context; deploy previews remain unconfigured.

The analytics script loads only after a visitor allows analytics. The site
sends page views and tracks clicks on APK download links and links to the
project's GitHub repository. Visitors can reject or change their choice using
Cookie settings in the footer.
