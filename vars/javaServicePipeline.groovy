import com.cathaldonohoe.pipeline.ImageTag

/**
 * Standard pipeline for a Maven-built Java service with a Dockerfile and a
 * Helm chart: build and test, build an image tagged with the commit,
 * load it into kind, deploy with Helm and smoke-test the result.
 *
 *   @Library('pipeline-library') _
 *   javaServicePipeline(
 *       imageName: 'my-service',
 *       chart: 'helm/my-service',
 *       port: 8080
 *   )
 *
 * Options:
 *   imageName    (required) Docker image name
 *   chart        (required) path to the Helm chart in the repo
 *   release      Helm release name, defaults to imageName
 *   service      Kubernetes service to smoke-test, defaults to release
 *   port         service port, default 8080
 *   healthPath   path that must return 2xx, default /actuator/health
 *   kindCluster  kind cluster name, default 'dev'
 *   namespace    Kubernetes namespace, default 'default'
 *   mavenGoals   Maven goals for the build stage, default 'verify'
 */
def call(Map config) {
    if (!config.imageName || !config.chart) {
        error 'javaServicePipeline: imageName and chart are required'
    }
    String imageName = config.imageName
    String chart = config.chart
    String release = config.release ?: imageName
    String service = config.service ?: release
    int port = config.port ?: 8080
    String healthPath = config.healthPath ?: '/actuator/health'
    String cluster = config.kindCluster ?: 'dev'
    String namespace = config.namespace ?: 'default'
    String mavenGoals = config.mavenGoals ?: 'verify'

    pipeline {
        agent any

        tools {
            jdk 'jdk21'
        }

        options {
            timestamps()
            timeout(time: 30, unit: 'MINUTES')
            buildDiscarder(logRotator(numToKeepStr: '20'))
            disableConcurrentBuilds()
        }

        stages {
            stage('Build & test') {
                steps {
                    script {
                        mavenVerify(goals: mavenGoals)
                    }
                }
            }

            stage('Build image') {
                steps {
                    script {
                        String tag = ImageTag.from(projectVersion(), env.GIT_COMMIT)
                        env.IMAGE_TAG = tag
                        env.IMAGE = buildImage(name: imageName, tag: tag)
                        currentBuild.description = env.IMAGE
                    }
                }
            }

            stage('Load into kind') {
                steps {
                    script {
                        kindLoad(image: env.IMAGE, cluster: cluster)
                    }
                }
            }

            stage('Deploy') {
                steps {
                    script {
                        withEnv(["KUBECONFIG=${kindKubeconfig(cluster)}"]) {
                            helmDeploy(
                                release: release,
                                chart: chart,
                                namespace: namespace,
                                values: ['image.tag': env.IMAGE_TAG]
                            )
                        }
                    }
                }
            }

            stage('Smoke test') {
                steps {
                    script {
                        withEnv(["KUBECONFIG=${kindKubeconfig(cluster)}"]) {
                            smokeTest(service: service, port: port, path: healthPath, namespace: namespace)
                        }
                    }
                }
            }
        }

        post {
            success {
                echo "Deployed ${env.IMAGE} to kind cluster '${cluster}'"
            }
            cleanup {
                deleteDir()
            }
        }
    }
}
