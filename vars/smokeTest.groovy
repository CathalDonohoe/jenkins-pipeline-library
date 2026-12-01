/**
 * Port-forwards to a Kubernetes service and polls an HTTP path until it
 * returns 2xx, failing the build if it never does.
 *
 *   smokeTest(service: 'my-service', port: 8080, path: '/actuator/health')
 */
def call(Map args) {
    if (!args.service || !args.port) {
        error 'smokeTest: service and port are required'
    }
    String namespace = args.namespace ?: 'default'
    String path = args.path ?: '/'
    int attempts = args.attempts ?: 30
    int localPort = 18080

    sh """
        kubectl port-forward svc/${args.service} ${localPort}:${args.port} --namespace ${namespace} > port-forward.log 2>&1 &
        PF_PID=\$!
        trap 'kill \$PF_PID 2>/dev/null || true' EXIT

        for i in \$(seq 1 ${attempts}); do
          if curl -sf http://localhost:${localPort}${path}; then
            echo
            echo 'Smoke test passed'
            exit 0
          fi
          sleep 2
        done

        echo 'Smoke test failed: ${path} never returned 2xx'
        cat port-forward.log
        exit 1
    """
}
