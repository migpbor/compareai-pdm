# Rode da raiz. Cada alvo carrega o ambiente de scripts/env.sh.
SHELL := /bin/bash
ENV := source scripts/env.sh &&
APP_ID := br.ufu.facom.compareai

.PHONY: check test test-ui build release install launch emulator wait-device screenshot local-properties dataset

local-properties:
	@test -f local.properties || ($(ENV) echo "sdk.dir=$$ANDROID_HOME" > local.properties)

check: local-properties ## build, lint e testes de JVM
	$(ENV) ./gradlew --console=plain assembleDebug lintDebug :domain:test :data:testDebugUnitTest :app:testDebugUnitTest

test: local-properties
	$(ENV) ./gradlew --console=plain :domain:test :data:testDebugUnitTest :app:testDebugUnitTest

test-ui: local-properties ## precisa do emulador ligado
	$(ENV) ./gradlew --console=plain :app:connectedDebugAndroidTest

build: local-properties
	$(ENV) ./gradlew --console=plain assembleDebug

release: local-properties ## APK em dist/
	$(ENV) ./gradlew --console=plain assembleRelease
	mkdir -p dist && cp app/build/outputs/apk/release/app-release.apk dist/CompareAI.apk

install: build
	$(ENV) adb install -r app/build/outputs/apk/debug/app-debug.apk

launch:
	$(ENV) adb shell monkey -p $(APP_ID) -c android.intent.category.LAUNCHER 1 >/dev/null

emulator:
	@mkdir -p build/logs
	$(ENV) nohup emulator -avd pdm -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect >build/logs/emulator.log 2>&1 &

wait-device:
	$(ENV) adb wait-for-device && until [ "$$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done; echo pronto

screenshot: ## make screenshot name=s2-categorias
	@mkdir -p docs/screens
	$(ENV) adb exec-out screencap -p > docs/screens/$(name).png && echo docs/screens/$(name).png

dataset: ## regera dataset/categorias.json e as imagens
	uv run -q --with pillow scripts/gen_dataset.py

