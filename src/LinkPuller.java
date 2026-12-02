import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import javax.swing.*;

// Link Puller: the HW2 layout and the Project 1 link puller put together.
// Type a website link, press Pull Links, and every link on that page is listed.
public class LinkPuller implements ActionListener {
    private JFrame mainFrame;
    private JLabel statusLabel;
    private JPanel inputPanel;
    private JPanel controlPanel;
    private JMenuBar menuBar;
    private JMenu fileMenu, editMenu, helpMenu;
    private JMenuItem newSearch, exit, cut, copy, paste, selectAll, howToUse;
    private JTextArea urlArea;        // typing area for the website link
    private JTextArea searchTermArea; // typing area for the optional search word
    private JTextArea linksArea;      // output area that shows the links
    private JTextArea activeArea;     // the text area that was clicked last (for the Edit menu)
    private JButton pullLinksButton, resetButton;
    private int WIDTH = 800;
    private int HEIGHT = 700;

    // every link found on the page
    private ArrayList<String> pageLinks = new ArrayList<String>();

    // colors
    private final Color PROBLEM_RED = new Color(190, 40, 40);
    private final Color SUCCESS_GREEN = new Color(40, 120, 60);
    private final Color INPUT_BLUE = new Color(232, 242, 255);
    private final Color BUTTON_GREEN = new Color(170, 220, 160);

    public LinkPuller() {
        prepareGUI();
    }

    public static void main(String[] args) {
        LinkPuller linkPuller = new LinkPuller();
        linkPuller.showLinkPuller();
    }

    private void prepareGUI() {
        mainFrame = new JFrame("Link Puller");
        mainFrame.setSize(WIDTH, HEIGHT);
        mainFrame.setLayout(new BorderLayout());
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        //menu at top
        newSearch = new JMenuItem("New Search");
        exit = new JMenuItem("Exit");
        cut = new JMenuItem("Cut");
        copy = new JMenuItem("Copy");
        paste = new JMenuItem("Paste");
        selectAll = new JMenuItem("Select All");
        howToUse = new JMenuItem("How to Use");
        newSearch.addActionListener(this);
        exit.addActionListener(this);
        cut.addActionListener(this);
        copy.addActionListener(this);
        paste.addActionListener(this);
        selectAll.addActionListener(this);
        howToUse.addActionListener(this);

        menuBar = new JMenuBar();
        fileMenu = new JMenu("File");
        editMenu = new JMenu("Edit");
        helpMenu = new JMenu("Help");
        fileMenu.add(newSearch);
        fileMenu.add(exit);
        editMenu.add(cut);
        editMenu.add(copy);
        editMenu.add(paste);
        editMenu.add(selectAll);
        helpMenu.add(howToUse);
        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(helpMenu);
        //end menu at top

        mainFrame.setJMenuBar(menuBar);

        statusLabel = new JLabel("", JLabel.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 10, 0, 10));
    }

    private void showLinkPuller() {

        // NORTH: link box + search word box + Pull Links button
        urlArea = makeInputArea();
        searchTermArea = makeInputArea();
        activeArea = urlArea;

        pullLinksButton = new JButton("Pull Links");
        pullLinksButton.setBackground(BUTTON_GREEN);
        resetButton = new JButton("Reset");

        pullLinksButton.setActionCommand("Pull Links");
        resetButton.setActionCommand("Reset");

        pullLinksButton.addActionListener(new ButtonClickListener());
        resetButton.addActionListener(new ButtonClickListener());

        JPanel labelColumn = new JPanel(new GridLayout(2, 1, 5, 5));
        labelColumn.add(new JLabel("Website link: "));
        labelColumn.add(new JLabel("Search word (optional): "));

        JPanel typingColumn = new JPanel(new GridLayout(2, 1, 5, 5));
        typingColumn.add(new JScrollPane(urlArea,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER));
        typingColumn.add(new JScrollPane(searchTermArea,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER));

        inputPanel = new JPanel(new BorderLayout(8, 5));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        inputPanel.add(labelColumn, BorderLayout.WEST);
        inputPanel.add(typingColumn, BorderLayout.CENTER);
        inputPanel.add(pullLinksButton, BorderLayout.EAST);
        mainFrame.add(inputPanel, BorderLayout.NORTH);

        // CENTER: scrollable list of the links that were found
        linksArea = new JTextArea();
        linksArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        linksArea.setEditable(false);
        linksArea.addFocusListener(new AreaFocusListener());

        JScrollPane linksScrollPane = new JScrollPane(linksArea);
        linksScrollPane.setBorder(BorderFactory.createTitledBorder("Links found"));
        mainFrame.add(linksScrollPane, BorderLayout.CENTER);

        // SOUTH: status message + reset button
        controlPanel = new JPanel();
        controlPanel.add(resetButton);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(statusLabel, BorderLayout.NORTH);
        southPanel.add(controlPanel, BorderLayout.SOUTH);
        mainFrame.add(southPanel, BorderLayout.SOUTH);

        resetProgram();
        mainFrame.setVisible(true);
    }

    // Makes a one-line typing area where pressing Enter starts the search
    private JTextArea makeInputArea() {
        JTextArea inputArea = new JTextArea(1, 30);
        inputArea.setFont(new Font("Monospaced", Font.PLAIN, 16));
        inputArea.setBackground(INPUT_BLUE);
        inputArea.addFocusListener(new AreaFocusListener());

        // pressing Enter pulls the links instead of adding a new line
        inputArea.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pullLinks");
        inputArea.getActionMap().put("pullLinks", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                pullLinks();
            }
        });
        return inputArea;
    }

    // Runs when Pull Links is pressed: reads the page, then shows the links
    private void pullLinks() {
        String pageLink = urlArea.getText().trim();
        String searchTerm = searchTermArea.getText().trim();

        linksArea.setText("");
        pageLinks.clear();

        if (pageLink.isEmpty()) {
            showStatus("Type a website link in the top box first.", PROBLEM_RED);
            return;
        }

        // Let the user leave off the https:// part
        if (!pageLink.contains("://")) {
            pageLink = "https://" + pageLink;
            urlArea.setText(pageLink);
        }

        // Try to read the page, and tell the user why if it does not work
        try {
            readLinksFromPage(pageLink);
        } catch (MalformedURLException ex) {
            showStatus("That link is mistyped. It should look like https://www.example.com", PROBLEM_RED);
            return;
        } catch (UnknownHostException ex) {
            showStatus("Could not find that website. Check the spelling and your internet.", PROBLEM_RED);
            return;
        } catch (FileNotFoundException ex) {
            showStatus("That website was found, but the page does not exist (broken link).", PROBLEM_RED);
            return;
        } catch (Exception ex) {
            showStatus("The website did not answer or would not let the program read the page.", PROBLEM_RED);
            return;
        }

        if (pageLinks.size() == 0) {
            showStatus("The page loaded, but there are no links on it.", PROBLEM_RED);
            return;
        }

        showMatchingLinks(searchTerm);
    }

    // Reads the page's HTML one line at a time and saves every link in pageLinks
    private void readLinksFromPage(String pageLink) throws IOException {
        URL pageUrl = new URL(pageLink);

        // A link with no website name in it (like https:// by itself) is mistyped
        if (pageUrl.getHost().isEmpty()) {
            throw new MalformedURLException("no website name");
        }

        URLConnection connection = openPage(pageUrl);

        // Some websites send you to a new address (like http to https), so read that one instead
        String movedTo = connection.getHeaderField("Location");
        if (movedTo != null) {
            pageUrl = new URL(pageUrl, movedTo);
            connection = openPage(pageUrl);
        }

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream()));
        pageUrl = connection.getURL(); // the address of the page that was really read
        String htmlLine;

        // Read the page one line at a time
        while ((htmlLine = reader.readLine()) != null) {

            // Find the first link in the line
            int startIndex = htmlLine.indexOf("href=");

            // Keep going until there are no more links in the line
            while (startIndex != -1) {

                // The link starts after href= and the quote mark (if there is one)
                int linkStart = startIndex + 5;
                if (linkStart < htmlLine.length() && "\"'".indexOf(htmlLine.charAt(linkStart)) != -1) {
                    linkStart++;
                }

                // Find where the link ends
                int endIndex = linkStart;
                while (endIndex < htmlLine.length() && "\"' <>".indexOf(htmlLine.charAt(endIndex)) == -1) {
                    endIndex++;
                }

                // A dot in front (like location.href=) means it is JavaScript code, not a link
                boolean insideScript = startIndex > 0 && htmlLine.charAt(startIndex - 1) == '.';

                if (!insideScript && linkStart < htmlLine.length()) {
                    // Cut the link out of the line and fix &amp;
                    String foundLink = htmlLine.substring(linkStart, endIndex).replace("&amp;", "&");
                    String fullLink = makeFullLink(pageUrl, foundLink);

                    // Save real links, but only once each
                    if (!fullLink.isEmpty() && !pageLinks.contains(fullLink)) {
                        pageLinks.add(fullLink);
                    }
                }

                // Look for the next link after this one
                startIndex = htmlLine.indexOf("href=", endIndex);
            }
        }
        reader.close();
    }

    // Connects to the page the same way a web browser would
    private URLConnection openPage(URL pageUrl) throws IOException {
        URLConnection connection = pageUrl.openConnection();
        connection.setRequestProperty("User-Agent", "Mozilla 5.0 (Windows; U; " + "Windows NT 5.1; en-US; rv:1.8.0.11) ");
        connection.setConnectTimeout(10000); // give up after 10 seconds
        connection.setReadTimeout(10000);
        return connection;
    }

    // Turns a link from the page into a full web address.
    // Short links like /about get the website added to the front.
    // Returns "" for things that are not web pages (#top, javascript:, mailto:).
    private String makeFullLink(URL pageUrl, String foundLink) {
        if (foundLink.isEmpty() || foundLink.startsWith("#")) {
            return "";
        }
        try {
            String fullLink = new URL(pageUrl, foundLink).toString();
            if (fullLink.startsWith("http")) {
                return fullLink;
            }
        } catch (MalformedURLException ex) {
            // not a web link, so skip it
        }
        return "";
    }

    // Shows only the links that contain the search word (all of them if the box is empty)
    private void showMatchingLinks(String searchTerm) {
        int matchCount = 0;

        for (String link : pageLinks) {
            if (link.toLowerCase().contains(searchTerm.toLowerCase())) {
                linksArea.append(link + "\n");
                matchCount++;
            }
        }
        linksArea.setCaretPosition(0); // scroll back up to the first link

        if (matchCount == 0) {
            showStatus("No links contain \"" + searchTerm + "\". Links on the page: " + pageLinks.size(), PROBLEM_RED);
        } else if (searchTerm.isEmpty()) {
            showStatus("Links found: " + matchCount, SUCCESS_GREEN);
        } else {
            showStatus("Links with \"" + searchTerm + "\": " + matchCount + " of " + pageLinks.size(), SUCCESS_GREEN);
        }
    }

    // Clears everything so the program is ready for a new search
    private void resetProgram() {
        urlArea.setText("");
        searchTermArea.setText("");
        linksArea.setText("");
        pageLinks.clear();
        showStatus("Type a website link, then press Pull Links.", Color.black);
        urlArea.requestFocus();
    }

    private void showStatus(String message, Color messageColor) {
        statusLabel.setText(message);
        statusLabel.setForeground(messageColor);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == cut)
            activeArea.cut();
        if (e.getSource() == paste)
            activeArea.paste();
        if (e.getSource() == copy)
            activeArea.copy();
        if (e.getSource() == selectAll) {
            activeArea.requestFocus();
            activeArea.selectAll();
        }
        if (e.getSource() == newSearch)
            resetProgram();
        if (e.getSource() == exit)
            System.exit(0);
        if (e.getSource() == howToUse)
            JOptionPane.showMessageDialog(mainFrame,
                    "1. Type a website link in the top box.\n"
                            + "2. Optional: type a search word to only see links that contain it.\n"
                            + "3. Press Pull Links (or the Enter key).\n"
                            + "4. Press Reset to clear everything and start over.\n\n"
                            + "If something goes wrong, the message at the bottom says why.",
                    "How to Use", JOptionPane.INFORMATION_MESSAGE);
    }

    private class ButtonClickListener implements ActionListener {
        public void actionPerformed(ActionEvent e) {
            String command = e.getActionCommand();

            if (command.equals("Pull Links")) {
                pullLinks();
            } else if (command.equals("Reset")) {
                resetProgram();
            }
        }
    }

    // Remembers which text area was clicked last, so the Edit menu works on that one
    private class AreaFocusListener extends FocusAdapter {
        public void focusGained(FocusEvent e) {
            activeArea = (JTextArea) e.getSource();
        }
    }
}
