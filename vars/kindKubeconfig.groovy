/**
 * Writes a kubeconfig for a kind cluster and returns its path.
 *
 *   withEnv(["KUBECONFIG=${kindKubeconfig('dev')}"]) { sh 'kubectl get pods' }
 *
 * Uses the cluster's internal address (dev-control-plane:6443), which works
 * from containers on the 'kind' Docker network, such as the local Jenkins.
 */
def call(String cluster) {
    String path = "${env.WORKSPACE}/.kubeconfig"
    sh "kind get kubeconfig --internal --name ${cluster} > '${path}'"
    return path
}
