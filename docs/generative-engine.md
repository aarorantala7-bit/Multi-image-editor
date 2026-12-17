# Offline generative engine decision
Status: architecture and setup UI only. No diffusion runtime or model weights shipped.

## Target
Evaluate MediaPipe's experimental Android image generator with a compatible SD 1.5 architecture, retaining safety checks. Google's Android guide recommends 8 GB RAM; device compatibility, GPU drivers, thermal behavior, and runtime memory must be tested. FLUX.2 klein is a later candidate, not an Android-ready dependency.

## Model pack
Keep approved model packs outside the APK in private app storage. A release-maintained catalog should specify pack identifier, engine compatibility, file sizes, SHA-256 digests, license, model version, and safety validation version. Require trusted catalog verification and sufficient storage before installation; stage and verify each file before activation. Do not load arbitrary weights or permit replacement of safety components. A failed or interrupted installation must leave the previous pack intact.

## Generation flow
Validate prompt and authorized reference images with local safety components. If safety components are missing or unavailable, do not start generation. Run verified inference in a background worker; do not expose intermediate images until checked. Check final output before preview, history or export. Support cancellation and avoid network calls. Do not persist rejected outputs. Use user-specified seeds and steps with hardware limits.

## Acceptance gates
1. Pin and compile the Android runtime; verify ARM64 device support.
2. Select a licensed, approved compatible model pack and validated offline prompt/image safety components.
3. Generate safe scenery/object examples in airplane mode, verify determinism and performance, test interruption and low storage.
4. Implement reference-conditioned generation; benchmark identity/pose fidelity without claiming multi-reference support that the engine lacks.
5. Connect learned-library retrieval and independently assigned pose metadata only after supported conditioning is verified.
6. Keep local edits available if the generator is unavailable.

Official MediaPipe overview: https://codelabs.developers.google.com/mp-image-generation-basic-android
