package com.cathaldonohoe.pipeline

import static org.junit.jupiter.api.Assertions.assertEquals
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.junit.jupiter.api.Assertions.assertTrue

import org.junit.jupiter.api.Test

class ImageTagTest {

    static final String SHA = '3f9c2ab71e0d4c5b8a9f'

    @Test
    void dropsSnapshotSuffixAndAppendsShortSha() {
        assertEquals('0.1.0-3f9c2ab', ImageTag.from('0.1.0-SNAPSHOT', SHA))
    }

    @Test
    void keepsReleaseVersionsAsTheyAre() {
        assertEquals('1.4.2-3f9c2ab', ImageTag.from('1.4.2', SHA))
    }

    @Test
    void replacesCharactersDockerDoesNotAllow() {
        assertEquals('1.0.0-rc-1-3f9c2ab', ImageTag.from('1.0.0+rc/1', SHA))
    }

    @Test
    void prefixesTagsThatWouldStartWithADotOrDash() {
        assertEquals('v.1-3f9c2ab', ImageTag.from('.1', SHA))
    }

    @Test
    void trimsWhitespaceFromShellOutput() {
        assertEquals('0.1.0-3f9c2ab', ImageTag.from('  0.1.0-SNAPSHOT\n', " ${SHA}\n"))
    }

    @Test
    void handlesShortCommitIds() {
        assertEquals('0.1.0-abc', ImageTag.from('0.1.0', 'abc'))
    }

    @Test
    void neverExceedsDockersTagLengthLimit() {
        String longVersion = '1.' * 100
        assertTrue(ImageTag.from(longVersion, SHA).length() <= ImageTag.MAX_LENGTH)
    }

    @Test
    void rejectsMissingInputs() {
        assertThrows(IllegalArgumentException) { ImageTag.from('', SHA) }
        assertThrows(IllegalArgumentException) { ImageTag.from(null, SHA) }
        assertThrows(IllegalArgumentException) { ImageTag.from('0.1.0', ' ') }
    }
}
