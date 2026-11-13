package nangorblast.view;

/** Pasangan View + InputSource untuk satu mode tampilan. */
public record UserInterface(GameView view, InputSource input) implements AutoCloseable {

    @Override
    public void close() {
        input.stop();
        view.close();
    }
}
