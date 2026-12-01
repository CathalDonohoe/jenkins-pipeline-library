/**
 * Returns the Maven project version from pom.xml.
 *
 *   String version = projectVersion()   // e.g. "0.1.0-SNAPSHOT"
 */
def call() {
    return sh(
        script: './mvnw -B -q help:evaluate -Dexpression=project.version -DforceStdout',
        returnStdout: true
    ).trim()
}
