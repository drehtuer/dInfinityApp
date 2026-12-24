package de.drehtuer.dinfinity.dicesets.install

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Which URLs the app will fetch from, and what it fetches
 * (`openspec/specs/dice-set-install/design.adoc`, "Installing from a URL or file").
 *
 * The forge cases exist so a user can paste the URL they are looking at. They
 * are **not** what makes an install safe: an unknown host is treated as a
 * plain archive and goes through exactly the same extraction and the same
 * validator.
 */
class InstallSourceTest {
    @Test
    fun `a github repository is fetched as a tarball`() {
        val source = InstallSource.of("https://github.com/ada/brass-and-bone")!!
        assertEquals(InstallSource.Kind.GitHub, source.kind)
        assertEquals("https://api.github.com/repos/ada/brass-and-bone/tarball/HEAD", source.archiveUrl)
        assertNull(source.subfolder)
    }

    @Test
    fun `a github tag is fetched as that tag`() {
        val source = InstallSource.of("https://github.com/ada/brass-and-bone/tree/v1.2.0")!!
        assertEquals("v1.2.0", source.reference)
        assertEquals("https://api.github.com/repos/ada/brass-and-bone/tarball/v1.2.0", source.archiveUrl)
    }

    @Test
    fun `a github folder installs from that folder`() {
        val source = InstallSource.of("https://github.com/ada/brass-and-bone/tree/main/sets/skulls")!!
        assertEquals("main", source.reference)
        assertEquals("sets/skulls", source.subfolder)
    }

    @Test
    fun `a gitlab project is fetched through the gitlab api`() {
        val source = InstallSource.of("https://gitlab.com/ada/brass-and-bone/-/tree/main")!!
        assertEquals(InstallSource.Kind.GitLab, source.kind)
        assertEquals(
            "https://gitlab.com/api/v4/projects/ada%2Fbrass-and-bone/repository/archive.tar.gz?sha=main",
            source.archiveUrl,
        )
    }

    @Test
    fun `a self-hosted gitlab is fetched from its own host`() {
        val source = InstallSource.of("https://git.example.org/team/dice/-/tree/main")!!
        assertEquals(InstallSource.Kind.GitLab, source.kind)
        assertEquals(
            "https://git.example.org/api/v4/projects/team%2Fdice/repository/archive.tar.gz?sha=main",
            source.archiveUrl,
        )
    }

    @Test
    fun `a gitlab subgroup keeps its whole path`() {
        val source = InstallSource.of("https://gitlab.com/group/subgroup/dice/-/tree/main")!!
        assertEquals(
            "https://gitlab.com/api/v4/projects/group%2Fsubgroup%2Fdice/repository/archive.tar.gz?sha=main",
            source.archiveUrl,
        )
    }

    @Test
    fun `codeberg is a gitea`() {
        val source = InstallSource.of("https://codeberg.org/ada/brass-and-bone")!!
        assertEquals(InstallSource.Kind.Gitea, source.kind)
        assertEquals("https://codeberg.org/api/v1/repos/ada/brass-and-bone/archive/HEAD.tar.gz", source.archiveUrl)
    }

    @Test
    fun `any https archive is fetched as it is`() {
        listOf(
            "https://example.org/dice/brass.zip",
            "https://example.org/dice/brass.tar.gz",
            "https://example.org/dice/brass.tgz",
        ).forEach { url ->
            val source = InstallSource.of(url)!!
            assertEquals(url, InstallSource.Kind.Archive, source.kind)
            assertEquals(url, source.archiveUrl)
        }
    }

    @Test
    fun `an unknown host that is not an archive is refused before anything is downloaded`() {
        assertNull(InstallSource.of("https://example.org/dice/"))
        assertNull(InstallSource.of("https://example.org/dice/index.html"))
    }

    @Test
    fun `plain http is refused, whatever it points at`() {
        assertNull(InstallSource.of("http://example.org/dice/brass.zip"))
        assertNull(InstallSource.of("http://github.com/ada/brass-and-bone"))
    }

    @Test
    fun `anything that is not a link at all is refused`() {
        listOf("", "   ", "not a url", "file:///etc/passwd", "javascript:alert(1)").forEach { url ->
            assertNull(url, InstallSource.of(url))
        }
    }

    @Test
    fun `a github url with no repository in it is refused`() {
        assertNull(InstallSource.of("https://github.com/ada"))
        assertNull(InstallSource.of("https://github.com/"))
    }

    @Test
    fun `the www name of github is github too`() {
        assertEquals(InstallSource.Kind.GitHub, source("https://www.github.com/ada/brass-and-bone").kind)
    }

    @Test
    fun `a tree with no ref after it is the default branch`() {
        // What a browser shows for a URL cut short; HEAD is the forge's own
        // answer to "no ref", where an empty one would be an API path that 404s.
        assertEquals("HEAD", source("https://github.com/ada/brass-and-bone/tree").reference)
        assertEquals("HEAD", source("https://gitlab.com/ada/brass-and-bone/-/tree").reference)
        assertEquals("HEAD", source("https://codeberg.org/ada/brass-and-bone/src").reference)
    }

    @Test
    fun `a gitlab project linked without a tree is fetched at its default branch`() {
        val gitlab = source("https://gitlab.com/ada/brass-and-bone")

        assertEquals(InstallSource.Kind.GitLab, gitlab.kind)
        assertEquals("HEAD", gitlab.reference)
        assertNull(gitlab.subfolder)
        assertEquals(
            "https://gitlab.com/api/v4/projects/ada%2Fbrass-and-bone/repository/archive.tar.gz?sha=HEAD",
            gitlab.archiveUrl,
        )
    }

    @Test
    fun `a gitlab folder installs from that folder`() {
        val gitlab = source("https://gitlab.com/ada/brass-and-bone/-/tree/main/sets/skulls")

        assertEquals("main", gitlab.reference)
        assertEquals("sets/skulls", gitlab.subfolder)
    }

    @Test
    fun `a gitlab link with no project before the dash is refused`() {
        assertNull(InstallSource.of("https://git.example.org/-/tree/main"))
        assertNull(InstallSource.of("https://gitlab.com/"))
    }

    @Test
    fun `a gitea url with no repository in it is refused`() {
        assertNull(InstallSource.of("https://codeberg.org/ada"))
    }

    @Test
    fun `an archive is recognised whatever case its suffix is written in`() {
        assertEquals(InstallSource.Kind.Archive, source("https://example.org/dice/BRASS.ZIP").kind)
    }

    @Test
    fun `the archive suffixes are the ones the document names`() {
        assertEquals(listOf(".zip", ".tar.gz", ".tgz"), InstallLimits.ARCHIVE_SUFFIXES)
    }

    @Test
    fun `the published limits are these`() {
        assertEquals(64L shl 20, InstallLimits.MAX_DOWNLOAD_BYTES)
        assertEquals(64L shl 20, InstallLimits.MAX_EXTRACTED_BYTES)
        assertEquals(500, InstallLimits.MAX_ENTRIES)
        assertEquals(5, InstallLimits.MAX_REDIRECTS)
        assertEquals(60L, InstallLimits.TIMEOUT.inWholeSeconds)
        assertEquals("https", InstallLimits.SCHEME)
    }

    @Test
    fun `a github source knows where to ask which commit its ref is at`() {
        assertEquals(
            "https://api.github.com/repos/ada/brass-and-bone/commits/v1.2.0",
            source("https://github.com/ada/brass-and-bone/tree/v1.2.0").commitUrl,
        )
    }

    @Test
    fun `a gitlab source asks its own host, self-hosted included`() {
        assertEquals(
            "https://git.example.org/api/v4/projects/ada%2Fbrass-and-bone/repository/commits/main",
            source("https://git.example.org/ada/brass-and-bone/-/tree/main").commitUrl,
        )
    }

    @Test
    fun `a gitea source asks for a log of one, because that is the endpoint it has`() {
        assertEquals(
            "https://codeberg.org/api/v1/repos/ada/brass-and-bone/commits?sha=main&limit=1&stat=false",
            source("https://codeberg.org/ada/brass-and-bone/src/branch/main").commitUrl,
        )
    }

    @Test
    fun `a gitea source with no branch named asks for the default one`() {
        // Gitea has no name for HEAD: asked for a branch called HEAD it returns
        // nothing, asked for no branch at all it returns the default one.
        val url = source("https://codeberg.org/ada/brass-and-bone").commitUrl

        assertEquals("https://codeberg.org/api/v1/repos/ada/brass-and-bone/commits?limit=1&stat=false", url)
    }

    @Test
    fun `a plain archive has nowhere to ask, because it has no commits`() {
        assertNull(source("https://example.org/dice/brass.zip").commitUrl)
    }

    @Test
    fun `a host that only looks like a forge is not treated as one`() {
        // Recognising a forge is what turns a URL into an API call on that forge's
        // own host, so the name has to be the host and not merely appear in the URL.
        assertNull(InstallSource.of("https://github.com.example.org/ada/brass-and-bone"))
        assertNull(InstallSource.of("https://example.org/github.com/ada/brass-and-bone"))
        assertNull(InstallSource.of("https://github.com@example.org/ada/brass-and-bone"))
        assertNull(InstallSource.of("https://codeberg.org.example.org/ada/brass-and-bone"))
    }

    @Test
    fun `an archive behind a borrowed forge name is fetched from where it really is`() {
        val borrowed = source("https://github.com@example.org/dice/brass.zip")

        assertEquals(InstallSource.Kind.Archive, borrowed.kind)
        assertEquals("https://github.com@example.org/dice/brass.zip", borrowed.archiveUrl)
    }

    @Test
    fun `an https link with no host in it is refused`() {
        assertNull(InstallSource.of("https:///dice/brass.zip"))
        assertNull(InstallSource.of("https:brass.zip"))
    }

    @Test
    fun `scheme and host are recognised in any case, as a browser would`() {
        assertEquals(InstallSource.Kind.GitHub, source("HTTPS://GitHub.COM/ada/brass-and-bone").kind)
    }

    @Test
    fun `a forge link pasted with white space around it is still that forge`() {
        val pasted = source("  https://github.com/ada/brass-and-bone\n")

        assertEquals(InstallSource.Kind.GitHub, pasted.kind)
        assertEquals("https://api.github.com/repos/ada/brass-and-bone/tarball/HEAD", pasted.archiveUrl)
    }

    private fun source(url: String): InstallSource = requireNotNull(InstallSource.of(url)) { "$url was not recognised" }
}
