/**
 * Builds a Docker image and returns its full reference.
 *
 *   String image = buildImage(name: 'my-service', tag: '1.2.0-3f9c2ab')
 *   buildImage(name: 'my-service', tag: 'dev', context: 'service', dockerfile: 'service/Dockerfile')
 */
def call(Map args) {
    if (!args.name || !args.tag) {
        error 'buildImage: name and tag are required'
    }
    String image = "${args.name}:${args.tag}"
    String context = args.context ?: '.'
    String dockerfileFlag = args.dockerfile ? "-f ${args.dockerfile}" : ''

    sh "docker build --pull ${dockerfileFlag} -t ${image} ${context}"
    return image
}
