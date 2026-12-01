/**
 * Loads a locally built image into a kind cluster.
 *
 *   kindLoad(image: 'my-service:1.2.0-3f9c2ab', cluster: 'dev')
 *
 * Goes through an image archive rather than `kind load docker-image`,
 * which can silently fail with Docker Desktop's containerd image store.
 */
def call(Map args) {
    if (!args.image || !args.cluster) {
        error 'kindLoad: image and cluster are required'
    }
    String archive = "${env.WORKSPACE}/.kind-image.tar"
    try {
        sh "docker save ${args.image} -o '${archive}'"
        sh "kind load image-archive '${archive}' --name ${args.cluster}"
    } finally {
        sh "rm -f '${archive}'"
    }
}
