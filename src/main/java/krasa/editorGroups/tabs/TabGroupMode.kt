package krasa.editorGroups.tabs

/** The criterion used to automatically group the open tabs of an editor window. */
enum class TabGroupMode {
  PARENT_FOLDER,
  SAME_NAME,
  LOGICAL_NAME,
  REGEX,
  BOOKMARK
}
