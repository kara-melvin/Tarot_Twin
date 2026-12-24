# The app never connects to the internet; updates are manual

Tarot Twin holds a private journal, so we promise that the app makes no network connection at all. That rules out automatic updates and even an "update available" notice: friends are told when a new version exists and download the installer themselves. We accepted slower, less reliable updating in exchange for a promise that is simple to state and to verify.

## Consequences

- Installing a new version over an old one must leave the person's data untouched, and every new version must open data written by every older version.
- Bundled content (card artwork, Interpretations) ships inside the installer; nothing is fetched at run time.
