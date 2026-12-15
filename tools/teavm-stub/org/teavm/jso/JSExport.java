package org.teavm.jso;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Compile-time placeholder for TeaVM's real annotation, used ONLY where TeaVM is not on the class
 * path (the JVM development server, the local checks and the Android build). The Maven build of
 * the web app uses the real org.teavm:teavm-jso library and never sees this file.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
public @interface JSExport {
}
