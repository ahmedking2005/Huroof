#!/bin/bash
# Local build for Huroof — applies the checklist §هـ network workarounds:
# JAVA_TOOL_OPTIONS carries preferIPv4Stack + explicit proxy props (extracted
# from $https_proxy at runtime; credentials are never written to any file).
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$HOME/workspace/jdk17"
export PATH="$JAVA_HOME/bin:$HOME/build-tools-env/gradle-9.0.0/bin:$PATH"

PROXY_PROPS=$(python3 - <<'PYEOF'
import os, urllib.parse
u = urllib.parse.urlparse(os.environ.get("https_proxy", ""))
if u.hostname:
    parts = [f"-Dhttp.proxyHost={u.hostname}", f"-Dhttps.proxyHost={u.hostname}"]
    if u.port:
        parts += [f"-Dhttp.proxyPort={u.port}", f"-Dhttps.proxyPort={u.port}"]
    if u.username:
        parts += [f"-Dhttp.proxyUser={urllib.parse.unquote(u.username)}",
                  f"-Dhttps.proxyUser={urllib.parse.unquote(u.username)}"]
    if u.password:
        parts += [f"-Dhttp.proxyPassword={urllib.parse.unquote(u.password)}",
                  f"-Dhttps.proxyPassword={urllib.parse.unquote(u.password)}"]
    print(" ".join(parts))
PYEOF
)
export JAVA_TOOL_OPTIONS="-Djava.net.preferIPv4Stack=true $PROXY_PROPS"
export GRADLE_OPTS="-Djava.net.preferIPv4Stack=true"

# Import the egress proxy CA into this JDK's cacerts if not already trusted
# (Gradle ignores -Djavax.net.ssl.trustStore; checklist §هـ, PDF Tools incident).
if [ -f /etc/ssl/certs/hatch-egress-ca.pem ]; then
  if ! keytool -list -cacerts -storepass changeit -alias hatch-egress >/dev/null 2>&1; then
    keytool -importcert -noprompt -cacerts -storepass changeit \
      -alias hatch-egress -file /etc/ssl/certs/hatch-egress-ca.pem || true
  fi
fi

gradle :app:testDebugUnitTest :app:assembleDebug --no-daemon "$@"
