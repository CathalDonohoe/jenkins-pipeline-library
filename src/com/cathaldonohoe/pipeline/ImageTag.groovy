package com.cathaldonohoe.pipeline

/**
 * Builds Docker image tags from a project version and a git commit,
 * e.g. version "0.1.0-SNAPSHOT" + commit "3f9c2ab71e..." gives "0.1.0-3f9c2ab".
 *
 * Every commit gets a unique, traceable tag, so Kubernetes always rolls out
 * the new image instead of reusing a cached one with the same tag.
 */
class ImageTag implements Serializable {

    static final int MAX_LENGTH = 128
    static final int SHORT_SHA_LENGTH = 7

    static String from(String version, String commitSha) {
        if (!version?.trim()) {
            throw new IllegalArgumentException('version is required')
        }
        if (!commitSha?.trim()) {
            throw new IllegalArgumentException('commitSha is required')
        }

        String base = version.trim().replaceFirst(/-SNAPSHOT$/, '')
        String sha = commitSha.trim().take(SHORT_SHA_LENGTH)
        String tag = (base + '-' + sha).replaceAll(/[^A-Za-z0-9_.-]/, '-')

        // Docker tags can't start with '.' or '-'
        if (tag.startsWith('.') || tag.startsWith('-')) {
            tag = 'v' + tag
        }
        return tag.take(MAX_LENGTH)
    }
}
