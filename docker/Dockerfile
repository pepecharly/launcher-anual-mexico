# Imagen para compilar el launcher sin instalar Java ni el Android SDK en la PC.
FROM eclipse-temurin:17-jdk

ENV ANDROID_HOME=/opt/android-sdk \
    GRADLE_VERSION=8.9
ENV PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:/opt/gradle-$GRADLE_VERSION/bin

RUN apt-get update \
 && apt-get install -y --no-install-recommends unzip wget \
 && rm -rf /var/lib/apt/lists/*

# Herramientas oficiales de Android (Google)
RUN wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O /tmp/tools.zip \
 && mkdir -p $ANDROID_HOME/cmdline-tools \
 && unzip -q /tmp/tools.zip -d $ANDROID_HOME/cmdline-tools \
 && mv $ANDROID_HOME/cmdline-tools/cmdline-tools $ANDROID_HOME/cmdline-tools/latest \
 && rm /tmp/tools.zip \
 && yes | sdkmanager --licenses > /dev/null \
 && sdkmanager "platforms;android-34" "build-tools;34.0.0" > /dev/null

# Gradle (oficial)
RUN wget -q https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip -O /tmp/gradle.zip \
 && unzip -q /tmp/gradle.zip -d /opt \
 && rm /tmp/gradle.zip

COPY compilar.sh /usr/local/bin/compilar.sh
RUN chmod +x /usr/local/bin/compilar.sh

WORKDIR /proyecto
CMD ["compilar.sh"]
