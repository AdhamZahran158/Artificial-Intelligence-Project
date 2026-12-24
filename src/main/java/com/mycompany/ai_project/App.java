package com.mycompany.ai_project;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class App extends Application {
    private Stage stage;
    private Match match=new Match(Match.Mode.LOCAL,ComputerPlayer.Level.MEDIUM,9,10);
    private Move.Kind tool=Move.Kind.PAWN;
    private BoardView board;
    private VBox playerList;
    private Label turnLabel,detailLabel,message,roundLabel;
    private Button localMode,computerMode,fourMode;
    private Button pawnButton,horizontalButton,verticalButton,undoButton,redoButton;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"computer-player");t.setDaemon(true);return t;
    });
    private Future<?> pending;
    private long generation;
    private boolean thinking;
    private static final String[] NAMES={"Jade","Terracotta","Indigo","Amber"};

    @Override public void start(Stage stage){
        this.stage=stage;
        BorderPane root=new BorderPane();
        root.getStyleClass().add("window");
        root.setTop(header());
        board=new BoardView(this::attempt);
        StackPane tabletop=new StackPane(board);
        tabletop.getStyleClass().add("tabletop");
        tabletop.setMinSize(340,340);
        board.widthProperty().bind(tabletop.widthProperty());
        board.heightProperty().bind(tabletop.heightProperty());
        VBox boardSection=new VBox(10,boardHeading(),tabletop);
        boardSection.setPadding(new Insets(24,26,24,28));
        VBox.setVgrow(tabletop,Priority.ALWAYS);
        ScrollPane sideScroll=new ScrollPane(sidebar());
        sideScroll.setFitToWidth(true);sideScroll.setFitToHeight(true);sideScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sideScroll.setPrefWidth(300);sideScroll.setMinWidth(280);sideScroll.setMaxWidth(320);
        sideScroll.getStyleClass().add("side-scroll");
        HBox body=new HBox(boardSection,sideScroll);
        HBox.setHgrow(boardSection,Priority.ALWAYS);
        root.setCenter(body);

        Scene scene=new Scene(root,1120,790);
        scene.getStylesheets().add(getClass().getResource("game.css").toExternalForm());
        scene.setOnKeyPressed(e->{
            if(e.isControlDown() && e.getCode()==javafx.scene.input.KeyCode.Z)undo();
            else if(e.isControlDown() && e.getCode()==javafx.scene.input.KeyCode.Y)redo();
            else if(e.getCode()==javafx.scene.input.KeyCode.ESCAPE)selectTool(Move.Kind.PAWN);
            else if(e.getCode()==javafx.scene.input.KeyCode.H)selectTool(Move.Kind.HORIZONTAL);
            else if(e.getCode()==javafx.scene.input.KeyCode.V)selectTool(Move.Kind.VERTICAL);
        });
        stage.setScene(scene);stage.setTitle("Crossing");stage.setMinWidth(900);stage.setMinHeight(660);
        refresh("");stage.show();
    }

    private HBox header(){
        Label mark=new Label("C");mark.getStyleClass().add("brand-mark");
        Label title=new Label("Crossing");title.getStyleClass().add("brand");
        Region space=new Region();HBox.setHgrow(space,Priority.ALWAYS);
        Button newGame=button("New match","primary");newGame.setOnAction(e->setup());
        Button reset=button("Restart","quiet");reset.setOnAction(e->restart());
        Button save=button("Save","quiet");save.setOnAction(e->save());
        Button load=button("Load","quiet");load.setOnAction(e->load());
        HBox header=new HBox(13,mark,title,space,reset,save,load,newGame);
        header.getStyleClass().add("header");header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox boardHeading(){
        localMode=button("Two players","mode-tab");
        computerMode=button("Player vs Computer","mode-tab");
        fourMode=button("Four players","mode-tab");
        localMode.setOnAction(e->setup(Match.Mode.LOCAL));
        computerMode.setOnAction(e->setup(Match.Mode.COMPUTER));
        fourMode.setOnAction(e->setup(Match.Mode.FOUR));
        HBox modes=new HBox(4,localMode,computerMode,fourMode);
        modes.setAlignment(Pos.CENTER_LEFT);
        modes.getStyleClass().add("mode-selector");
        roundLabel=new Label();roundLabel.getStyleClass().add("muted");
        Region spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);
        HBox box=new HBox(12,modes,spacer,roundLabel);box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(0,5,0,5));return box;
    }
    private VBox sidebar(){
        turnLabel=new Label();turnLabel.getStyleClass().add("turn-title");turnLabel.setWrapText(true);
        detailLabel=new Label();detailLabel.getStyleClass().add("muted");detailLabel.setWrapText(true);
        VBox turnBox=new VBox(5,turnLabel,detailLabel);turnBox.getStyleClass().add("turn-box");
        playerList=new VBox(8);
        Separator sep=new Separator();
        Label actionTitle=new Label("Your move");actionTitle.getStyleClass().add("section-title");
        pawnButton=button("Move pawn","tool");pawnButton.setMaxWidth(Double.MAX_VALUE);
        horizontalButton=button("Horizontal wall","tool");horizontalButton.setMaxWidth(Double.MAX_VALUE);
        verticalButton=button("Vertical wall","tool");verticalButton.setMaxWidth(Double.MAX_VALUE);
        pawnButton.setOnAction(e->selectTool(Move.Kind.PAWN));
        horizontalButton.setOnAction(e->selectTool(Move.Kind.HORIZONTAL));
        verticalButton.setOnAction(e->selectTool(Move.Kind.VERTICAL));
        message=new Label();message.setWrapText(true);message.getStyleClass().add("message");
        VBox actions=new VBox(8,actionTitle,pawnButton,horizontalButton,verticalButton,message);
        Region spacer=new Region();VBox.setVgrow(spacer,Priority.ALWAYS);
        undoButton=button("Undo","quiet");redoButton=button("Redo","quiet");
        undoButton.setMaxWidth(Double.MAX_VALUE);redoButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(undoButton,Priority.ALWAYS);HBox.setHgrow(redoButton,Priority.ALWAYS);
        undoButton.setOnAction(e->undo());redoButton.setOnAction(e->redo());
        HBox history=new HBox(8,undoButton,redoButton);
        VBox panel=new VBox(15,turnBox,playerList,sep,actions,spacer,history);
        panel.getStyleClass().add("sidebar");panel.setPrefWidth(300);panel.setMinWidth(280);panel.setMaxWidth(320);
        return panel;
    }

    private Button button(String text,String style){
        Button b=new Button(text);b.getStyleClass().add(style);return b;
    }

    private String name(int player){
        return match.mode==Match.Mode.COMPUTER?(player==0?"You":"Computer"):NAMES[player];
    }
    private String levelName(){String l=match.level.name().toLowerCase();return Character.toUpperCase(l.charAt(0))+l.substring(1);}

    private VBox playerCard(Position s,int player){
        Circle dot=new Circle(8,BoardView.COLORS[player]);
        Label name=new Label(name(player));name.getStyleClass().add("player-name");
        Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
        Label count=new Label(s.walls(player)+" walls");count.getStyleClass().add("wall-count");
        HBox title=new HBox(8,dot,name,gap,count);title.setAlignment(Pos.CENTER_LEFT);
        FlowPane inventory=new FlowPane(3,3);
        for(int i=0;i<s.initialWalls;i++){
            Region bar=new Region();bar.setPrefSize(14,6);bar.setMinSize(14,6);
            bar.setStyle("-fx-background-radius:2; -fx-background-color:"+ (i<s.walls(player)?"#806049":"#E5DED1")+";");
            inventory.getChildren().add(bar);
        }
        VBox card=new VBox(7,title,inventory);card.getStyleClass().add("player-card");
        if(s.turn==player && s.winner<0)card.getStyleClass().add("active-player");
        return card;
    }

    private void refresh(String status){
        Position s=match.position();
        boolean human=!thinking&&!match.computerTurn()&&s.winner<0;
        styleTool(localMode,match.mode==Match.Mode.LOCAL);
        styleTool(computerMode,match.mode==Match.Mode.COMPUTER);
        styleTool(fourMode,match.mode==Match.Mode.FOUR);
        roundLabel.setText(s.size+" × "+s.size+"  /  Turn "+(s.ply+1));
        turnLabel.setText(s.winner>=0?name(s.winner)+" wins!":thinking||match.computerTurn()?"Computer's turn":name(s.turn)+"'s turn");
        detailLabel.setText(s.winner>=0?"The finish line is yours.":thinking||match.computerTurn()?"Choosing a move…":
                s.turn==0?"Reach the top edge":s.turn==1?"Reach the bottom edge":s.turn==2?"Reach the right edge":"Reach the left edge");
        playerList.getChildren().clear();
        for(int p=0;p<s.players;p++)playerList.getChildren().add(playerCard(s,p));
        pawnButton.setDisable(!human);
        horizontalButton.setDisable(!human||s.walls(s.turn)==0);
        verticalButton.setDisable(!human||s.walls(s.turn)==0);
        if(s.walls(s.turn)==0)tool=Move.Kind.PAWN;
        styleTool(pawnButton,tool==Move.Kind.PAWN);
        styleTool(horizontalButton,tool==Move.Kind.HORIZONTAL);
        styleTool(verticalButton,tool==Move.Kind.VERTICAL);
        undoButton.setDisable(!match.canUndo());redoButton.setDisable(!match.canRedo());
        message.setText(status.isEmpty()?(s.winner>=0?"Start a new match or restart to play again.":!human?"":tool==Move.Kind.PAWN?
                "Choose a highlighted square.":"Hover over a crossing and click to place a wall."):status);
        message.getStyleClass().remove("error");
        board.update(s,tool,human);
    }
    private void styleTool(Button b,boolean active){
        b.getStyleClass().remove("selected");if(active)b.getStyleClass().add("selected");
    }
    private void selectTool(Move.Kind kind){
        if(thinking||match.computerTurn()||match.position().winner>=0)return;
        if(kind!=Move.Kind.PAWN&&match.position().walls(match.position().turn)==0)return;
        tool=kind;refresh("");
    }
    private void attempt(Move m){
        if(thinking||match.computerTurn())return;
        String error=match.position().invalidReason(m);
        if(error!=null){message.setText(error);message.getStyleClass().remove("error");message.getStyleClass().add("error");return;}
        match.play(m);tool=Move.Kind.PAWN;refresh("");startComputer();
    }

    private void cancelComputer(){
        generation++;if(pending!=null)pending.cancel(true);
        pending=null;thinking=false;
    }

    private void startComputer(){
        if(!match.computerTurn())return;
        thinking=true;refresh("");
        Position snapshot=match.position();long token=++generation;
        ComputerPlayer.Level level=match.level;
        pending=worker.submit(()->{
            try{
                ComputerPlayer.Result result=new ComputerPlayer().choose(snapshot,level);
                Platform.runLater(()->{
                    if(token!=generation||snapshot!=match.position())return;
                    thinking=false;
                    match.play(result.move);tool=Move.Kind.PAWN;refresh("");
                });
            }catch(RuntimeException ex){
                Platform.runLater(()->{
                    if(token!=generation)return;
                    thinking=false;
                    // A legal pawn move also keeps the game playable if a search fails.
                    match.play(snapshot.pawnMoves(snapshot.turn).get(0));refresh("");
                });
            }
        });
    }

    private void setup(){ setup(match.mode); }

    private void setup(Match.Mode initialMode){
        Dialog<Match> dialog=new Dialog<>();dialog.initOwner(stage);dialog.setTitle("New match");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("game.css").toExternalForm());
        ButtonType play=new ButtonType("Play",ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL,play);
        dialog.getDialogPane().lookupButton(play).getStyleClass().add("primary");

        ToggleGroup modes=new ToggleGroup();
        RadioButton local=new RadioButton("Two players");
        RadioButton computer=new RadioButton("Player vs Computer");
        RadioButton four=new RadioButton("Four players");
        local.setToggleGroup(modes);local.setUserData(Match.Mode.LOCAL);
        computer.setToggleGroup(modes);computer.setUserData(Match.Mode.COMPUTER);
        four.setToggleGroup(modes);four.setUserData(Match.Mode.FOUR);
        modes.selectToggle(initialMode==Match.Mode.COMPUTER?computer:initialMode==Match.Mode.FOUR?four:local);
        VBox modeOptions=new VBox(12,local,computer,four);
        modeOptions.getStyleClass().add("mode-options");

        ToggleGroup levels=new ToggleGroup();
        RadioButton easy=new RadioButton("Easy");
        RadioButton medium=new RadioButton("Medium");
        RadioButton hard=new RadioButton("Hard");
        easy.setToggleGroup(levels);easy.setUserData(ComputerPlayer.Level.EASY);
        medium.setToggleGroup(levels);medium.setUserData(ComputerPlayer.Level.MEDIUM);
        hard.setToggleGroup(levels);hard.setUserData(ComputerPlayer.Level.HARD);
        levels.selectToggle(match.level==ComputerPlayer.Level.EASY?easy:match.level==ComputerPlayer.Level.HARD?hard:medium);
        HBox levelOptions=new HBox(14,easy,medium,hard);
        levelOptions.disableProperty().bind(modes.selectedToggleProperty().isNotEqualTo(computer));

        ComboBox<Integer> sizes=new ComboBox<>();sizes.getItems().addAll(5,7,9,11,13);sizes.setValue(match.position().size);
        Spinner<Integer> walls=new Spinner<>(0,20,initialMode==match.mode?match.position().initialWalls:initialMode==Match.Mode.FOUR?5:10);
        sizes.setMaxWidth(Double.MAX_VALUE);walls.setMaxWidth(Double.MAX_VALUE);
        modes.selectedToggleProperty().addListener((o,a,b)->{
            if(b!=null)walls.getValueFactory().setValue(b==four?5:10);
        });
        GridPane fields=new GridPane();fields.setHgap(20);fields.setVgap(16);fields.setPadding(new Insets(18));
        Label modeTitle=new Label("Game mode");
        GridPane.setValignment(modeTitle,javafx.geometry.VPos.TOP);
        fields.addRow(0,modeTitle,modeOptions);fields.addRow(1,new Label("Difficulty"),levelOptions);
        fields.addRow(2,new Label("Board size"),sizes);fields.addRow(3,new Label("Walls per player"),walls);
        dialog.getDialogPane().setContent(fields);
        dialog.setResultConverter(b->{
            if(b!=play)return null;
            Match.Mode mode=(Match.Mode)modes.getSelectedToggle().getUserData();
            ComputerPlayer.Level level=(ComputerPlayer.Level)levels.getSelectedToggle().getUserData();
            return new Match(mode,level,sizes.getValue(),walls.getValue());
        });
        dialog.showAndWait().ifPresent(this::replace);
    }
    private void replace(Match next){cancelComputer();match=next;tool=Move.Kind.PAWN;refresh("");startComputer();}
    private void restart(){
        if(match.position().ply>0 && !confirm("Restart this match?"))return;
        replace(new Match(match.mode,match.level,match.position().size,match.position().initialWalls));
    }
    private boolean confirm(String text){
        Alert alert=new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.CANCEL,ButtonType.OK);alert.initOwner(stage);
        return alert.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    private void undo(){
        if(!match.canUndo())return;
        cancelComputer();match.undo();
        if(match.mode==Match.Mode.COMPUTER&&match.computerTurn()&&match.canUndo())match.undo();
        tool=Move.Kind.PAWN;refresh("");startComputer();
    }
    private void redo(){
        if(!match.canRedo())return;
        cancelComputer();match.redo();
        if(match.mode==Match.Mode.COMPUTER&&match.computerTurn()&&match.canRedo())match.redo();
        tool=Move.Kind.PAWN;refresh("");startComputer();
    }
    private FileChooser chooser(){
        FileChooser chooser=new FileChooser();chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Crossing match (*.crossing)","*.crossing"));return chooser;
    }
    private void save(){
        FileChooser chooser=chooser();chooser.setInitialFileName("match.crossing");
        File file=chooser.showSaveDialog(stage);
        if(file!=null)try{match.save(file.toPath());refresh("Match saved.");}catch(Exception e){refresh("Could not save this match.");}
    }
    private void load(){
        File file=chooser().showOpenDialog(stage);
        if(file!=null)try{replace(Match.load(file.toPath()));}catch(Exception e){refresh("Could not open this match.");}
    }
    @Override public void stop(){cancelComputer();worker.shutdownNow();}
    public static void main(String[] args){launch(args);}
}


