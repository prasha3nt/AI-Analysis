@echo off
 

set PATH=C:/Program Files/Java/jdk1.8.0_202/bin
     
set JAVA_HOME=C:/Program Files/Java/jdk1.8.0_202
set JBOSS_LIB=../../jboss-eap-7.0/modules/system/layers/base

echo %JBOSS_LIB%

echo %JAVA_HOME%

echo %JAVA_HOME%

set ANT_HOME=D:\apache-ant-1.10.11-bin\apache-ant-1.10.11
set ANT_OPTS=-Xms512m -Xmx1024m

D:/apache-ant-1.10.11-bin/apache-ant-1.10.11/bin/ant -verbose -buildfile "build.xml" -logfile build.log

pause