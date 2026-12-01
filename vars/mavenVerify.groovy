/**
 * Runs the Maven wrapper and publishes JUnit results, even when tests fail.
 *
 *   mavenVerify()
 *   mavenVerify(goals: 'clean verify -Pintegration')
 */
def call(Map args = [:]) {
    String goals = args.goals ?: 'verify'

    // The executable bit is lost when the wrapper is committed from Windows
    sh 'chmod +x mvnw'
    try {
        sh "./mvnw -B ${goals}"
    } finally {
        junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
    }
}
