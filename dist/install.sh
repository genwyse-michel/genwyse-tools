#!/bin/sh
mvn install:install-file \
  -DgroupId=com.genwyse \
  -DartifactId=genwyse-tools \
  -Dpackaging=jar \
  -Dversion=1.3.2 \
  -Dfile=genwyse-tools-1.3.2.jar \
  -DgeneratePom=true
