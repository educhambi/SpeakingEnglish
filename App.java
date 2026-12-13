/** Navigation between screens (implemented by Main). */
public interface App {
    UserStore store();
    void onLogin(UserStore.User user, boolean remember);
    void logout();
    void goHome();
    /** Opens the practice/level chooser of one main option (preferred may be null). */
    void openOption(Content.Option option, Content.Mode preferred);
    /** song is only used by the Songs option (null otherwise). */
    void startLesson(Content.Option option, Content.Mode mode, int level, Song song);
    void finishLesson(Content.Option option, Content.Mode mode, int level, int stars, int xpGain, int mistakes, Song song);
}
