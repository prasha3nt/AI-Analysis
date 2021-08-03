@echo off
 

set PATH=D:/Java/jdk1.8.0_45/bin
     
set JAVA_HOME=D:/Java/jdk1.8.0_45
set JBOSS_LIB=../../../jboss-eap-7.0/modules/system/layers/base

echo %JBOSS_LIB%

echo %JAVA_HOME%

echo %JAVA_HOME%

set ANT_HOME=D:\Apache_Ant-1.8.1
set ANT_OPTS=-Xms512m -Xmx1024m

D:/Apache_Ant-1.8.1/bin/ant -verbose -buildfile "build.xml" -logfile build.log

pause