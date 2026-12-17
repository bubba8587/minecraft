<!-- dte:A2 -->
# Cloud sessions: the container

- `bash tools/container-setup.sh` sets everything below up (about 15 s): JDK 25 at `/opt/jdk25` (`export JAVA_HOME=/opt/jdk25`; Java 25 is required for 26.x), Xvfb and software Vulkan, and the Maven mirror. On a non-root VM it puts the JDK in `~/.local/jdk25` and installs packages through passwordless `sudo`; its last line prints the `JAVA_HOME` to use.
- Maven Central rate-limits the cloud IP; `~/.gradle/init.d/central-mirror.gradle` rewrites it to Google's Central mirror.
- Client game tests: Xvfb's GLX visual doesn't suit Minecraft's OpenGL backend, so the game falls back to its Vulkan backend, which needs `mesa-vulkan-drivers` and `libvulkan1`. Run `xvfb-run -a -s "-screen 0 1280x720x24 +extension GLX +render -noreset" ./gradlew :<mod>:runClientGameTest -PclientTests=<parts>`. Screenshots land in `mods/<mod>/build/run/clientGameTest/screenshots/`.
- A fresh checkout's first build downloads Minecraft and the toolchain: about a minute; later builds use the cache.
- Tag pushes may fail from a cloud session: merge, push, stop, and remind the owner to create the tag or release on GitHub.
