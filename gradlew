#!/usr/bin/env bash

##############################################################################
##
##  Gradle start up script for UN*X
##
##############################################################################

# Attempt to set APP_HOME
# Resolve links: $0 may be a link
app_path=$0
while
    [ -h "$app_path" ]
do
    ls=$(ls -ld "$app_path")
    link=${ls#*' -> '}
    case $link in
      /*) app_path=$link ;;
      *)  app_path=$(dirname "$app_path")/$link ;;
    esac
done

APP_HOME=$(cd -P "$(dirname "$app_path")/.." >/dev/null 2>&1 && pwd)
APP_NAME=$(basename "$0")
APP_BASE_NAME=${APP_NAME:0:${#APP_NAME}-4}

# Use the maximum available, or set MAX_FD != -1 to use that value.
MAX_FD=maximum

warn () {
  echo "$*"
}

die () {
  echo
  echo "$*"
  echo
  exit 1
}

# OS specific support (must be 'true' or 'false').
cygwin=false
msys=false
darwin=false
nonstop=false
case "$(uname)" in
  CYGWIN* )         cygwin=true  ;;
  Darwin* )         darwin=true  ;;
  MSYS* | MINGW* )  msys=true    ;;
  NONSTOP* )        nonstop=true ;;
esac

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar


# Determine the java command to use to start the JVM.
if [ -n "$JAVA_HOME" ] ; then
  if [ -x "$JAVA_HOME/jre/bin/java" ] ; then
    JAVACMD="$JAVA_HOME/jre/bin/java"
  else
    JAVACMD="$JAVA_HOME/bin/java"
  fi
  if [ ! -x "$JAVACMD" ] ; then
    die "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
  fi
else
  JAVACMD=java
  which java >/dev/null 2>&1 || die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
fi

# Increase the maximum stack size if needed.
if [ "$cygwin" = "false" -a "$darwin" = "false" -a "$nonstop" = "false" ] ; then
  if [ "$msys" = "true" ] ; then
    MAX_FD_CMD=$(ulimit -H -n 2>/dev/null || ulimit -H)
    if [ $? -eq 0 ] ; then
      if [ "$MAX_FD_CMD" != "none" ] ; then
        MAX_FD=$MAX_FD_CMD
      fi
    fi
  else
    MAX_FD_CMD=$(ulimit -H -n 2>/dev/null || ulimit -H)
    if [ $? -eq 0 ] ; then
      MAX_FD=$MAX_FD_CMD
    fi
  fi
fi

# Collect all arguments for the java command, including the JVM options, as
# an array for later use.
if [ "$cygwin" = "false" -a "$darwin" = "false" -a "$nonstop" = "false" ] ; then
  # Due to the use of this value in "$@" handling in loop below, a single quote
  # must be escaped in the value.
  for arg in "$@" ; do
    # Break the up the array into individual arguments for each loop below
    eval "JVM_ARGS_$arg=..."
  done
  # TODO: Implement proper handling of JVM args (currently unsupported)
  if [ -n "$JVM_ARGS" ] ; then
    die "ERROR: JVM args are not supported in this wrapper script."
  fi
fi

exec "$JAVACMD" ${JVM_OPTS:-$JAVA_OPTS} -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
