SHELL = /bin/bash

all:

generate-svgs:
	plantuml -tsvg "**.puml"
	plantuml -tpng "**.puml"

clean:
	$(RM) *.svg *.png
