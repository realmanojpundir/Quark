package com.manojpundir.quark.data.localmedia

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PathFolderTest {
    @Test
    fun `a song's folder is its own path, named by its last part`() {
        assertThat(pathFolder("/storage/emulated/0/Music/Quark/")).isEqualTo(PathFolder("/storage/emulated/0/Music/Quark", "Quark"))
    }

    @Test
    fun `a playlist's folder inside Flow is its own folder`() {
        val folder = pathFolder("/storage/emulated/0/Download/Flow/Road Trip/")

        assertThat(folder.name).isEqualTo("Road Trip")
        assertThat(folder.id).isNotEqualTo(pathFolder("/storage/emulated/0/Download/Flow/").id)
    }

    @Test
    fun `two folders with one name stay apart`() {
        assertThat(pathFolder("/storage/emulated/0/Music/Quark/").id).isNotEqualTo(pathFolder("/storage/emulated/0/Download/Flow/").id)
    }

    @Test
    fun `a song with no path has no folder name`() {
        assertThat(pathFolder("")).isEqualTo(PathFolder("", ""))
    }
}
