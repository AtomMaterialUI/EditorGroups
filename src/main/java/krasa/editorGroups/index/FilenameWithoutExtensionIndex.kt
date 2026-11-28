package krasa.editorGroups.index

import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.newvfs.impl.VirtualFileSystemEntry
import com.intellij.util.indexing.*
import com.intellij.util.io.EnumeratorStringDescriptor
import com.intellij.util.io.KeyDescriptor
import org.jetbrains.annotations.NonNls

/** Maps the lowercase file name without extension to the files having it, for fast case-insensitive lookup. */
internal class FilenameWithoutExtensionIndex : ScalarIndexExtension<String>() {
  override fun getName(): ID<String, Void> = NAME

  override fun getIndexer(): DataIndexer<String, Void, FileContent> = DataIndexer { inputData ->
    mapOf(FileUtil.getNameWithoutExtension(inputData.fileName).lowercase() to null)
  }

  override fun getKeyDescriptor(): KeyDescriptor<String> = EnumeratorStringDescriptor.INSTANCE

  @Suppress("UnstableApiUsage")
  override fun getInputFilter(): FileBasedIndex.InputFilter =
    FileBasedIndex.InputFilter { file -> file is VirtualFileSystemEntry && !file.isDirectory }

  override fun dependsOnFileContent(): Boolean = false

  override fun getVersion(): Int = 4

  @Suppress("CompanionObjectInExtension")
  companion object {
    @JvmField
    val NAME: @NonNls ID<String, Void> = ID.create("krasa.FilenameWithoutExtensionIndex")
  }
}
