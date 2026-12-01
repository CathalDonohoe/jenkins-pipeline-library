/**
 * Installs or upgrades a Helm release and waits for it to become ready.
 *
 *   helmDeploy(
 *       release: 'my-service',
 *       chart: 'helm/my-service',
 *       namespace: 'default',
 *       values: ['image.tag': '1.2.0-3f9c2ab']
 *   )
 */
def call(Map args) {
    if (!args.release || !args.chart) {
        error 'helmDeploy: release and chart are required'
    }
    String namespace = args.namespace ?: 'default'
    String timeout = args.timeout ?: '5m'

    String setFlags = ''
    Map values = args.values ?: [:]
    for (Map.Entry entry : values.entrySet()) {
        setFlags += " --set ${entry.key}=${entry.value}"
    }

    sh """
        helm upgrade --install ${args.release} ${args.chart} \\
          --namespace ${namespace} --create-namespace \\
          --wait --timeout ${timeout}${setFlags}
    """
}
