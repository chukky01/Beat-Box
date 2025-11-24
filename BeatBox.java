import javax.sound.midi.*;     // MIDI classes for music playback
import javax.swing.*;          // Swing classes for GUI components
import java.awt.*;             // AWT classes for layout management
import java.util.ArrayList;    // Dynamic array for storing checkboxes

import static javax.sound.midi.ShortMessage.*;  // Static import of MIDI message constants


// Main class for a 16x16 grid beat sequencer with MIDI playback
public class BeatBox {
    // Stores the 256 checkboxes (16 instruments x 16 beats)
    private ArrayList<JCheckBox>checkboxList;
    
    // MIDI components for music playback
    private Sequencer sequencer;   // Main controller for MIDI playback
    private Sequence sequence;     // Container for MIDI tracks
    private Track track;           // Individual track containing MIDI events

    // Names of 16 percussion instruments displayed in the GUI
    String[] instrumentNames = {"Bass Drum", "Closed Hi-Hat",
    "Open Hi-Hat", "Acoustic Snare", "Crash Cymbal", "Hand Clap",
    "High Tom", "Hi Bongo", "Maracas", "Whistle", "Low Conga",
    "Cowbell", "Vibraslap", "Low-mid Tom", "High Agogo",
    "Open Hi Conga"};

    // MIDI note numbers corresponding to each instrument
    int[] instruments = {35, 42, 46, 38, 49, 39, 50, 60, 70, 72, 64, 56, 58, 47, 67, 63};

    // Main entry point - creates BeatBox instance and builds GUI
    public static void main(String[] args) {
        new BeatBox().buildGUI();
    }

    // Builds the complete graphical user interface
    public void buildGUI(){
        // Create main window with title
        JFrame frame = new JFrame("Cyber Beatbox");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        // Use BorderLayout with margin spacing
        BorderLayout layout = new BorderLayout();
        JPanel background = new JPanel(layout);
        background.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Box for vertical button layout on the right
        Box buttonBox = new Box(BoxLayout.Y_AXIS);

        // Start button - begins playback
        JButton start = new JButton("Start");
        start.addActionListener(e -> buildTrackAndStart());  // Calls track builder when clicked
        buttonBox.add(start);

        // Stop button - halts playback
        JButton stop = new JButton("Stop");
        stop.addActionListener(e -> sequencer.stop());  // Stops sequencer when clicked
        buttonBox.add(stop);

        // Tempo Up button - increases speed by 3%
        JButton upTempo = new JButton("Tempo Up");
        upTempo.addActionListener(e -> changeTempo(1.03f));
        buttonBox.add(upTempo);

        // Tempo Down button - decreases speed by 3%
        JButton downTempo = new JButton("Tempo Down");
        downTempo.addActionListener(e -> changeTempo(0.97f));
        buttonBox.add(downTempo);

        // Box for instrument names on the left
        Box nameBox = new Box(BoxLayout.Y_AXIS);
        for(String instrumentName: instrumentNames){
            JLabel instrumentLabel = new JLabel(instrumentName);
            instrumentLabel.setBorder(BorderFactory.createEmptyBorder(4,1,4,1));
            nameBox.add(instrumentLabel);
        }

        // Add button and name boxes to background panel
        background.add(BorderLayout.EAST, buttonBox);
        background.add(BorderLayout.WEST, nameBox);

        // Add background panel to frame's content pane
        frame.getContentPane().add(background);

        // Create 16x16 grid for checkboxes in center
        GridLayout grid = new GridLayout(16, 16);
        grid.setVgap(1);  // Vertical spacing between cells
        grid.setHgap(2);  // Horizontal spacing between cells

        JPanel mainPanel = new JPanel(grid);
        background.add(BorderLayout.CENTER, mainPanel);

        // Create and add 256 checkboxes (16 instruments x 16 beats)
        checkboxList = new ArrayList<>();
        for(int i = 0; i < 256; i++){
            JCheckBox c = new JCheckBox();
            c.setSelected(false);
            checkboxList.add(c);
            mainPanel.add(c);
        }

        // Initialize MIDI system
        setUpMidi();

        // Set window properties and display
        frame.setBounds(50,50,300,300);
        frame.pack();  // Size to fit components
        frame.setVisible(true);
    }

    // Initializes MIDI sequencer, sequence, and track
    private void setUpMidi(){
        try{
            sequencer = MidiSystem.getSequencer();  // Get system sequencer
            sequencer.open();                       // Open it for use
            sequence = new Sequence(Sequence.PPQ, 4);  // PPQ timing, 4 ticks per quarter note
            track = sequence.createTrack();         // Create empty track
            sequencer.setTempoInBPM(120);           // Set default tempo
        } catch (Exception e){
            e.printStackTrace();  // Print errors to console
        }
    }
        
    // Builds MIDI track from checkbox selections and starts playback
    private void buildTrackAndStart(){
        int[] trackList;  // Array to hold beat pattern for one instrument

        // Clear old track and create new one
        sequence.deleteTrack(track);
        track = sequence.createTrack();

        // Process each instrument row (16 total)
        for(int i = 0; i < 16; i++){
            trackList = new int[16];  // Reset for each instrument
            
            int key = instruments[i];  // MIDI note for this instrument

            // Check each beat checkbox in this row
            for(int j = 0; j < 16; j++){
                JCheckBox jc = checkboxList.get(j + 16 * i);  // Calculate checkbox index
                if(jc.isSelected()){
                    trackList[j] = key;  // Add instrument note if checked
                } else{
                    trackList[j] = 0;    // Add silence if unchecked
                }
            }

            // Convert checkbox pattern to MIDI events
            makeTracks(trackList);
            // Add control change event at end of each instrument's pattern
            track.add(makeEvent(CONTROL_CHANGE, 1, 127, 0, 16));
        }

        // Add program change event at tick 15 (standard for percussion tracks)
        track.add(makeEvent(PROGRAM_CHANGE, 9, 1, 0, 15));

        // Set sequence and start playback
        try{
            sequencer.setSequence(sequence);
            sequencer.setLoopCount(sequencer.LOOP_CONTINUOUSLY);  // Loop indefinitely
            sequencer.setTempoInBPM(120);
            sequencer.start();  // Begin playback

        } catch (Exception e){
            e.printStackTrace();
        }

    }

    // Adjusts playback tempo by multiplier
    private void changeTempo(float tempoMultiplier){
        float tempoFactor = sequencer.getTempoFactor();  // Get current tempo
        sequencer.setTempoFactor( tempoFactor * tempoMultiplier);  // Apply multiplier
    }

    // Converts an array of notes into MIDI track events
    private void makeTracks(int[] list){
        for(int i = 0; i < 16; i++){
            int key = list[i];

            // If note value is not zero, create note on/off events
            if(key != 0){
                // NOTE_ON at beat position i (volume 100)
                track.add(makeEvent(NOTE_ON, 9, key, 100, i));
                // NOTE_OFF at next beat position (i + 1)
                track.add(makeEvent(NOTE_OFF, 9, key, 100, i + 1));
            }
        }
    }

    // Helper method to create MIDI events
    public static MidiEvent makeEvent(int cmd, int chn1, int one, int two, int tick){
        MidiEvent event = null;
        try{
            ShortMessage msg = new ShortMessage();  // Create short MIDI message
            msg.setMessage(cmd, chn1, one, two);    // Set command, channel, data bytes
            event = new MidiEvent(msg, tick);       // Create event at specified tick position
        }catch (Exception e){
            e.printStackTrace();
        }
        return event;
    }
}
