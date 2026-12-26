# GemScout visual references and labeling notes

This file records public visual references used to define the first gem-deposit detector. The screenshots are linked, not copied into this repository; retain their original attribution and licensing.

## Confirmed visual classes

| Class | Reference | Visible cues |
|---|---|---|
| Level 1 gem deposit | https://riseofkingdomsguides.com/how-to-gather-a-lot-of-gems-in-rise-of-kingdoms/ | Resource-point popup says "Level 1 Gem Deposit"; red gem icon; reserves 10; Gatherer field; GATHER button |
| Level 2 gem deposit | https://www.allclash.com/how-to-farm-1000-gems-per-day-in-rise-of-kingdoms/ | Popup says "Level 2 Gem Deposit"; red gem icon; reserves 20; Gatherer field; GATHER button |

## Detection policy

1. Do not classify a map object as a gem mine from the red icon alone. Require the detail panel text or a high-confidence visual match plus a second independent cue.
2. Read the deposit level from the popup title ("Level N Gem Deposit") when OCR is available. Treat the reserves value as a consistency check, not the only classifier.
3. A mine is eligible only when the Gatherer field is "None" (or a localized equivalent) and the popup exposes a working GATHER action. If a gatherer name is present, classify it as occupied.
4. Level 2 ranks ahead of Level 1. Within a level, prefer the nearest candidate. Never tap when confidence is below the configured threshold.
5. The references above show detail popups, not enough map-view examples to train a reliable detector for locating tiny deposits on the world map. A real map-view dataset with varied zoom, terrain, daylight/night mode, language, and screen resolutions is still required before automatic discovery can be enabled.

## Public learning references

- Gem collection walkthrough: https://www.youtube.com/watch?v=EMoOFDd0zso
- Resource gathering guide (gem gathering chapter): https://www.youtube.com/watch?v=YjrJYE3LcII
- Open-source example of a map scan / template-matching approach: https://github.com/DerHosenmann/rok-bot
- Current gem deposit overview: https://riseofkingdomsguides.com/how-to-gather-a-lot-of-gems-in-rise-of-kingdoms/

## Next implementation milestone

Implement screen capture with Android MediaProjection consent, then create a local review screen that stores user-approved screenshots and allows labeling: gem level, occupied/free, zoom, language, and lighting. Do not activate unattended taps until precision and false-positive rate are measured against this dataset.
