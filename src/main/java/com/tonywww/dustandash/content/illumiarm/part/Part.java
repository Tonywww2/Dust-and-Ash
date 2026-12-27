package com.tonywww.dustandash.content.illumiarm.part;

/** Something of an Illumiarm that a data pack describes. The parts do without the game, so that the tests can read them; see {@link Parts} for the rest. */
public interface Part {
    /** {@code namespace:path}, after the place of its file. */
    String id();

    /** The item that is this part: {@code "namespace:path"}, or {@code "#namespace:path"} for all of a tag. */
    String item();

    /** What a part is good for; the names are those of the folders. */
    enum Kind {
        BODY("bodies"),
        FORM("forms"),
        MIRROR("mirrors"),
        CORE("cores"),
        MARK("marks"),
        PETAL("petals"),
        REACTION("reactions");

        private final String folder;

        Kind(String folder) {
            this.folder = folder;
        }

        public String folder() {
            return folder;
        }
    }
}
