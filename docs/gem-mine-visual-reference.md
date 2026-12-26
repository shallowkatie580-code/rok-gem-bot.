# Gem mine visual references

These public screenshots are reference examples for the in-game **deposit information popup**, not a complete training set for map-wide object detection.

## Level 1 reference
- Source: https://riseofkingdomsguides.com/how-to-gather-a-lot-of-gems-in-rise-of-kingdoms/
- Screenshot: https://riseofkingdomsguides.com/wp-content/uploads/2022/01/Farming-Gems.jpg
- Visible signals: "Level 1 Gem Deposit", "Reserves 10", "Gatherer None", and the "GATHER" button.

## Level 2 reference
- Source: https://www.allclash.com/how-to-farm-1000-gems-per-day-in-rise-of-kingdoms/
- Screenshot: https://allclash.com/wp-content/uploads/2021/01/rise-of-kingdoms-gem-farming-scout-gem-tiles.jpg
- Visible signals: "Level 2 Gem Deposit", "Reserves 20", "Gatherer None", and the "GATHER" button.

## How the prototype uses these references
- The on-device OCR parser looks for the level label, reserve count, and gatherer field in a screenshot captured with Android's MediaProjection consent flow.
- It marks a mine as free only when the recognized gatherer field explicitly says "None". Missing or uncertain gatherer text is never treated as free.
- It does not yet detect gem icons across the world map, pan the map, read march availability, or issue gather commands.
- OCR confidence here is a rule-based estimate, not a calibrated machine-learning probability.

The screenshots are examples from public guides and remain the property of their respective publishers.
