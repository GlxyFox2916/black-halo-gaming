# Device profile

## Confirmed target

| Item | Value |
|---|---|
| Manufacturer / model | OPPO A78 4G |
| Model identifier | CPH2565 |
| SoC | Qualcomm Snapdragon 680 |
| CPU | Octa-core |
| GPU | Adreno 610 |
| RAM | 8 GB |
| Android | 15 |
| ColorOS | 15 |
| OEM gaming technology | Trinity Engine |

## Compatibility approach
The first prototype targets this device but should remain compatible with other Android devices where practical.

## Measurement policy
- Show only metrics obtainable through documented APIs or explicitly supported interfaces.
- Display Unavailable rather than inventing FPS, GPU load, temperature, or clock readings.
- Distinguish Android-reported memory information from total physical RAM.
- Do not promise performance gains from changing a visual profile.

## OEM integration
Trinity Engine is treated as proprietary OEM functionality unless OPPO publishes a supported interface or source component. The app will not attempt to modify privileged system services.
