NPM := npm --prefix html
HTML_DIST := html/build/web
HTML_ZIP := html/build/distributions/nyamnyam-html.zip
JAVA17_HOME ?= $(shell /usr/libexec/java_home -v 17 2>/dev/null)
GRADLE := $(if $(JAVA17_HOME),JAVA_HOME="$(JAVA17_HOME)" ,)./gradlew
LAN_IP := $(shell ipconfig getifaddr en0 2>/dev/null || ipconfig getifaddr en1 2>/dev/null || hostname -I 2>/dev/null | awk '{print $$1}')

.PHONY: compile web-runtime web-dev html-build html-serve html-zip promote-stages compile-room compile-area compile-tiles compile-tilesets compile-assets

compile:
	$(GRADLE) :core:compileJava :desktop:compileJava :html:compileJava

web-runtime:
	$(GRADLE) :html:prepareWebRuntime

web-dev: web-runtime html/node_modules/.package-lock.json
	@echo "Local: http://localhost:5174"
	@if [ -n "$(LAN_IP)" ]; then echo "Red local: http://$(LAN_IP):5174"; else echo "Red local: no se pudo detectar la IP"; fi
	$(NPM) run dev -- --host 0.0.0.0 --port 5174 --strictPort

html/node_modules/.package-lock.json: html/package-lock.json
	$(NPM) ci

html-build: web-runtime html/node_modules/.package-lock.json
	$(NPM) run build

html-serve: html-build
	$(NPM) run preview -- --host 127.0.0.1 --port 8000

html-zip: html-build
	mkdir -p html/build/distributions
	cd $(HTML_DIST) && zip -r -q -FS ../distributions/nyamnyam-html.zip .

promote-stages:
	@if [ -z "$(STAGES)" ]; then echo 'Usage: make promote-stages STAGES="3 4 5"'; exit 2; fi
	python3 tools/promote_stages.py $(STAGES)

compile-room:
	python3 tools/compile_area.py $(if $(ROOM),the_lobby --room "$(ROOM)",--all) --force

compile-area:
	@if [ -z "$(AREA)" ]; then echo 'Usage: make compile-area AREA=the_lobby'; exit 2; fi
	python3 tools/compile_area.py $(AREA) $(if $(FORCE),--force,)

compile-tiles:
	python3 tools/export_tiles.py $(if $(THEME),"$(THEME)",)

compile-tilesets:
	python3 tools/export_tiled_tilesets.py $(if $(TILESET),"$(TILESET)",)

.PHONY: export-assets
export-assets:
	python3 tools/export_assets.py

compile-assets:
ifneq ($(wildcard design/art/),)
	$(MAKE) export-assets
endif
	$(GRADLE) --offline :desktop:previewActorAtlas
	python3 tools/compile_assets.py

.PHONY: compile-legacy-assets
compile-legacy-assets:
	python3 tools/export_nyam.py
	python3 tools/export_projectiles.py
	python3 tools/export_creatures.py
	python3 tools/export_bubbles.py
	python3 tools/export_soda.py
	python3 tools/export_fire.py
	python3 tools/export_sprites.py
	python3 tools/export_environment.py
	python3 tools/export_room_backgrounds.py
	$(MAKE) compile-tiles
	$(MAKE) compile-tilesets
