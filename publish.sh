#!/usr/bin/env bash

if [[ -z "$1" ]]; then
  echo "Usage: $0 <new version>"
  exit 1
fi

new_version="$1"

set -e

mvn clean package
mvn source:jar

artifactId="$(xmllint --xpath "string(/*[local-name()='project']/*[local-name()='artifactId'])" pom.xml)"

mvn deploy:deploy-file \
  -DgroupId=blackboard.org.jenkins-ci.plugins \
  -DartifactId=$artifactId \
  -Dpackaging=hpi \
  -Dversion=$new_version-$(git rev-parse --short HEAD) \
  -Dfile=target/$artifactId.hpi \
  -Dsources=target/$artifactId-sources.jar \
  -DrepositoryId=nexus-core-learn-dev-bbpd-io \
  -Durl=https://nexus-learn.dev.bbpd.io/repository/thirdparty/
