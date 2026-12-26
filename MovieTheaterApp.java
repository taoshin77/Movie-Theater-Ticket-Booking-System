// Swing components build the desktop GUI (windows, tabs, buttons, tables).
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.List;
/**
 * Movie Theater Ticket Booking System
 * Java Swing + Object Serialization (no external database required).
 * Compile: javac MovieTheaterApp.java
 * Run:     java MovieTheaterApp
 */
/**
 * Main application window.
 * This class connects the four screens and shares one DataStore object
 * so every screen reads and updates the same movie, customer and ticket data.
 */
/** Main window: owns the shared data store and all four application screens. */
public class MovieTheaterApp extends JFrame  {
    private final DataStore store = new DataStore();
    private final JTabbedPane tabs = new JTabbedPane();
    private final MoviePanel moviePanel = new MoviePanel();
    private final CustomerPanel customerPanel = new CustomerPanel();
    private final TicketPanel ticketPanel = new TicketPanel();
    private final ReportPanel reportPanel = new ReportPanel();
    /**
     * Creates the main window, adds all four forms and prepares the menu.
     * The data files are loaded when DataStore is created.
     */
    public MovieTheaterApp()  {
        super("Movie Theater Ticket Booking System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 720);
        setLocationRelativeTo(null);
        tabs.addTab("Movies", moviePanel);
        tabs.addTab("Customers", customerPanel);
        tabs.addTab("Book Tickets", ticketPanel);
        tabs.addTab("Reports", reportPanel);
        add(tabs, BorderLayout.CENTER);
        setJMenuBar(createMenuBar());
        addWindowListener(new java.awt.event.WindowAdapter()  {
            @Override public void windowClosing(java.awt.event.WindowEvent e)  {
                store.saveAll();
            }
        });
        refreshAll();
    }
    /**
     * Builds the Navigate menu.
     * Each menu item selects the matching tab; Exit saves data first.
     */
    /** Creates menu commands for moving between the four screens. */
    private JMenuBar createMenuBar()  {
        JMenuBar bar = new JMenuBar();
        JMenu menu = new JMenu("Navigate");
        JMenuItem movies = new JMenuItem("Movie Form");
        JMenuItem customers = new JMenuItem("Customer Form");
        JMenuItem tickets = new JMenuItem("Ticket Form");
        JMenuItem reports = new JMenuItem("Reports");
        JMenuItem exit = new JMenuItem("Exit");
        movies.addActionListener(e -> tabs.setSelectedIndex(0));
        customers.addActionListener(e -> tabs.setSelectedIndex(1));
        tickets.addActionListener(e ->  {
            refreshTicketChoices(); tabs.setSelectedIndex(2);
        });
        reports.addActionListener(e ->  {
            reportPanel.refresh(); tabs.setSelectedIndex(3);
        });
        exit.addActionListener(e ->  {
            store.saveAll(); dispose();
        });
        menu.add(movies);
        menu.add(customers);
        menu.add(tickets);
        menu.add(reports);
        menu.addSeparator();
        menu.add(exit);
        bar.add(menu);
        return bar;
    }
    /**
     * Refreshes every screen after startup so the tables show saved records.
     */
    private void refreshAll()  {
        moviePanel.refresh();
        customerPanel.refresh();
        refreshTicketChoices();
        ticketPanel.refresh();
        reportPanel.refresh();
    }
    private void refreshTicketChoices()  {
        ticketPanel.refreshChoices();
    }
    /**
     * Shared helper panel used by the four screens.
     * It keeps common table, button, message and selection code in one place.
     */
    /** Common GUI helpers reused by the Movie, Customer, Ticket and Report screens. */
    private abstract class BasePanel extends JPanel  {
        BasePanel()  {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        }
        DefaultTableModel model(String... columns)  {
            return new DefaultTableModel(columns, 0)  {
                @Override public boolean isCellEditable(int r, int c)  {
                    return false;
                }
            };
        }
        JTable table(DefaultTableModel model)  {
            JTable t = new JTable(model);
            t.setRowHeight(24);
            t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            return t;
        }
        JPanel buttons(JButton... buttons)  {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
            for (JButton b : buttons) p.add(b);
            return p;
        }
        void message(String text)  {
            JOptionPane.showMessageDialog(this, text);
        }
        int selectedId(JTable table)  {
            int row = table.getSelectedRow();
            if (row < 0) return -1;
            return Integer.parseInt(table.getValueAt(row, 0).toString());
        }
    }
    /**
     * Movie Form:
     * Add, edit, delete and search movies. Genre is selected with radio buttons.
     * Movie data is saved separately in movies.dat.
     */
    /** Movie management screen: add, edit, remove and search movie records. */
    private class MoviePanel extends BasePanel  {
        private final JTextField title = new JTextField(18);
        private final JTextField duration = new JTextField(7);
        private final JTextField price = new JTextField(8);
        private final JTextField search = new JTextField(15);
        private final ButtonGroup genreGroup = new ButtonGroup();
        private final Map<MovieGenre, JRadioButton> genreButtons = new EnumMap<>(MovieGenre.class);
        private final DefaultTableModel tableModel = model("ID", "Title", "Genre", "Duration (min)", "Price");
        private final JTable table = table(tableModel);
        private int selectedId = -1;
        MoviePanel()  {
            JPanel form = new JPanel(new GridBagLayout());
            form.setBorder(BorderFactory.createTitledBorder("Movie Details"));
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(5,5,5,5);
            c.anchor = GridBagConstraints.WEST;
            addField(form, c, 0, "Movie Title:", title);
            JPanel genrePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            for (MovieGenre g : MovieGenre.values())  {
                JRadioButton rb = new JRadioButton(g.toString());
                genreGroup.add(rb);
                genrePanel.add(rb);
                genreButtons.put(g, rb);
            }
            genreButtons.get(MovieGenre.ACTION).setSelected(true);
            addField(form, c, 1, "Genre:", genrePanel);
            addField(form, c, 2, "Duration (minutes):", duration);
            addField(form, c, 3, "Ticket Price:", price);
            JButton add = new JButton("Add Movie");
            JButton update = new JButton("Update Selected");
            JButton delete = new JButton("Delete Selected");
            JButton clear = new JButton("Clear");
            add.addActionListener(e -> addMovie());
            update.addActionListener(e -> updateMovie());
            delete.addActionListener(e -> deleteMovie());
            clear.addActionListener(e -> clearForm());
            JPanel top = new JPanel(new BorderLayout());
            top.add(form, BorderLayout.CENTER);
            top.add(buttons(add, update, delete, clear), BorderLayout.SOUTH);
            JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            searchPanel.add(new JLabel("Search title/genre:"));
            searchPanel.add(search);
            JButton find = new JButton("Search");
            find.addActionListener(e -> refresh());
            searchPanel.add(find);
            search.addActionListener(e -> refresh());
            // Keep the form and search controls together at the top.
            JPanel northPanel = new JPanel(new BorderLayout(5, 5));
            northPanel.add(top, BorderLayout.CENTER);
            northPanel.add(searchPanel, BorderLayout.SOUTH);
            // The table now receives the remaining space in the window.
            add(northPanel, BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
            table.setPreferredScrollableViewportSize(new Dimension(850, 300));
            table.getSelectionModel().addListSelectionListener(e ->  {
                if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) loadSelected();
            });
        }
        private void addField(JPanel p, GridBagConstraints c, int row, String label, Component field)  {
            c.gridx=0;
            c.gridy=row;
            p.add(new JLabel(label), c);
            c.gridx=1;
            p.add(field, c);
        }
        private MovieGenre selectedGenre()  {
            for (var entry : genreButtons.entrySet()) if (entry.getValue().isSelected()) return entry.getKey();
            return MovieGenre.ACTION;
        }
        // Reads the form, validates values, creates a Movie and saves the list.
        private void addMovie()  {
            try  {
                String name = title.getText().trim();
                int mins = Integer.parseInt(duration.getText().trim());
                BigDecimal cost = new BigDecimal(price.getText().trim());
                if (name.isEmpty() || mins <= 0 || cost.signum() <= 0) throw new IllegalArgumentException();
                store.movies.add(new Movie(store.nextMovieId++, name, selectedGenre(), mins, cost));
                store.saveMovies();
                clearForm();
                refresh();
                ticketPanel.refreshChoices();
                reportPanel.refresh();
            } catch (Exception ex)  {
                message("Enter a title, positive duration and positive price.");
            }
        }
        // Updates the selected movie without changing its unique ID.
        private void updateMovie()  {
            if (selectedId < 0)  {
                message("Select a movie from the table first.");
                return;
            }
            try  {
                Movie m = store.findMovie(selectedId);
                String name = title.getText().trim();
                int mins = Integer.parseInt(duration.getText().trim());
                BigDecimal cost = new BigDecimal(price.getText().trim());
                if (m == null || name.isEmpty() || mins <= 0 || cost.signum() <= 0) throw new IllegalArgumentException();
                m.title=name;
                m.genre=selectedGenre();
                m.durationMinutes=mins;
                m.ticketPrice=cost;
                store.saveMovies();
                refresh();
                ticketPanel.refreshChoices();
                reportPanel.refresh();
            } catch (Exception ex)  {
                message("Invalid movie information.");
            }
        }
        // Deleting a movie also removes tickets that refer to that movie.
        private void deleteMovie()  {
            if (selectedId < 0)  {
                message("Select a movie first.");
                return;
            }
            Movie m=store.findMovie(selectedId);
            int answer=JOptionPane.showConfirmDialog(this, "Delete " + m.title + " and its bookings?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
            store.movies.removeIf(x -> x.id == selectedId);
            store.tickets.removeIf(x -> x.movieId == selectedId);
            store.saveAll();
            clearForm();
            refresh();
            ticketPanel.refreshChoices();
            ticketPanel.refresh();
            reportPanel.refresh();
        }
        private void loadSelected()  {
            int row=table.getSelectedRow();
            selectedId=Integer.parseInt(table.getValueAt(row,0).toString());
            Movie m=store.findMovie(selectedId);
            if (m != null)  {
                title.setText(m.title);
                duration.setText(String.valueOf(m.durationMinutes));
                price.setText(m.ticketPrice.toPlainString());
                genreButtons.get(m.genre).setSelected(true);
            }
        }
        private void clearForm()  {
            title.setText("");
            duration.setText("");
            price.setText("");
            genreButtons.get(MovieGenre.ACTION).setSelected(true);
            selectedId=-1;
            table.clearSelection();
        }
        // Rebuilds the movie JTable and applies the title/genre search text.
        void refresh()  {
            tableModel.setRowCount(0);
            String q=search.getText().trim().toLowerCase();
            store.movies.stream().filter(m -> (m.title+" "+m.genre).toLowerCase().contains(q))
            .sorted(Comparator.comparing(m -> m.title))
            .forEach(m -> tableModel.addRow(new Object[] {
                m.id,m.title,m.genre,m.durationMinutes,m.ticketPrice
            }));
        }
    }
    /**
     * Customer Form:
     * Maintains customer name, phone and email information.
     * Customer records are stored in customers.dat.
     */
    /** Customer management screen: stores contact details for ticket customers. */
    private class CustomerPanel extends BasePanel  {
        private final JTextField name=new JTextField(20), phone=new JTextField(15), email=new JTextField(20), search=new JTextField(15);
        private final DefaultTableModel tableModel=model("ID","Full Name","Phone","Email");
        private final JTable table=table(tableModel);
        private int selectedId=-1;
        CustomerPanel()  {
            JPanel form=new JPanel(new GridBagLayout());
            form.setBorder(BorderFactory.createTitledBorder("Customer Details"));
            GridBagConstraints c=new GridBagConstraints();
            c.insets=new Insets(5,5,5,5);
            c.anchor=GridBagConstraints.WEST;
            field(form,c,0,"Full Name:",name);
            field(form,c,1,"Phone:",phone);
            field(form,c,2,"Email:",email);
            JButton add=new JButton("Add Customer"), update=new JButton("Update Selected"), delete=new JButton("Delete Selected"), clear=new JButton("Clear");
            add.addActionListener(e->addCustomer());
            update.addActionListener(e->updateCustomer());
            delete.addActionListener(e->deleteCustomer());
            clear.addActionListener(e->clearForm());
            JPanel top=new JPanel(new BorderLayout());
            top.add(form,BorderLayout.CENTER);
            top.add(buttons(add,update,delete,clear),BorderLayout.SOUTH);
            JPanel find=new JPanel(new FlowLayout(FlowLayout.LEFT));
            find.add(new JLabel("Search name/phone:"));
            find.add(search);
            JButton searchBtn=new JButton("Search");
            searchBtn.addActionListener(e->refresh());
            find.add(searchBtn);
            search.addActionListener(e->refresh());
            // Place the form and search bar above the customer table.
            JPanel northPanel = new JPanel(new BorderLayout(5, 5));
            northPanel.add(top, BorderLayout.CENTER);
            northPanel.add(find, BorderLayout.SOUTH);
            // CENTER allows the customer list to expand with the window.
            add(northPanel, BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
            table.setPreferredScrollableViewportSize(new Dimension(850,300));
            table.getSelectionModel().addListSelectionListener(e-> {
                if(!e.getValueIsAdjusting() && table.getSelectedRow()>=0) loadSelected();
            });
        }
        private void field(JPanel p,GridBagConstraints c,int row,String label,Component comp) {
            c.gridx=0;
            c.gridy=row;
            p.add(new JLabel(label),c);
            c.gridx=1;
            p.add(comp,c);
        }
        // Basic phone validation: digits, spaces, brackets, + and hyphen.
        private boolean validPhone(String s) {
            return s.matches("\\+?[0-9()\\-\\s]{7,18}");
        }
        // Checks customer fields before adding a new customer record.
        private void addCustomer() {
            String n=name.getText().trim(), p=phone.getText().trim(), em=email.getText().trim();
            if(n.isEmpty()||!validPhone(p)||(!em.isEmpty()&&!em.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) {
                message("Enter a name, valid phone number and valid (optional) email.");
                return;
            }
            store.customers.add(new Customer(store.nextCustomerId++,n,p,em));
            store.saveCustomers();
            clearForm();
            refresh();
            ticketPanel.refreshChoices();
        }
        private void updateCustomer() {
            if(selectedId<0) {
                message("Select a customer first.");
                return;
            }
            String n=name.getText().trim(), p=phone.getText().trim(), em=email.getText().trim();
            if(n.isEmpty()||!validPhone(p)||(!em.isEmpty()&&!em.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) {
                message("Check the customer information.");
                return;
            }
            Customer x=store.findCustomer(selectedId);
            if(x!=null) {
                x.fullName=n;
                x.phone=p;
                x.email=em;
                store.saveCustomers();
                refresh();
                ticketPanel.refreshChoices();
            }
        }
        // Removes the customer and their related ticket bookings.
        private void deleteCustomer() {
            if(selectedId<0) {
                message("Select a customer first.");
                return;
            }
            Customer x=store.findCustomer(selectedId);
            if(JOptionPane.showConfirmDialog(this,"Delete "+x.fullName+" and their tickets?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            store.customers.removeIf(c->c.id==selectedId);
            store.tickets.removeIf(t->t.customerId==selectedId);
            store.saveAll();
            clearForm();
            refresh();
            ticketPanel.refreshChoices();
            ticketPanel.refresh();
            reportPanel.refresh();
        }
        private void loadSelected() {
            int r=table.getSelectedRow();
            selectedId=Integer.parseInt(table.getValueAt(r,0).toString());
            Customer x=store.findCustomer(selectedId);
            if(x!=null) {
                name.setText(x.fullName);
                phone.setText(x.phone);
                email.setText(x.email);
            }
        }
        private void clearForm() {
            name.setText("");
            phone.setText("");
            email.setText("");
            selectedId=-1;
            table.clearSelection();
        }
        void refresh() {
            tableModel.setRowCount(0);
            String q=search.getText().trim().toLowerCase();
            store.customers.stream().filter(c->(c.fullName+" "+c.phone).toLowerCase().contains(q)).sorted(Comparator.comparing(c->c.fullName)).forEach(c->tableModel.addRow(new Object[] {
                c.id,c.fullName,c.phone,c.email
            }));
        }
    }
    /**
     * Ticket Form:
     * Connects one customer with one movie, a show date/time and a seat.
     * Ticket is the link entity between Customer and Movie.
     */
    /** Booking screen: connects a customer, a movie, a show date/time and a seat. */
    private class TicketPanel extends BasePanel  {
        private final JComboBox<CustomerChoice> customerBox=new JComboBox<>();
        private final JComboBox<MovieChoice> movieBox=new JComboBox<>();
        private final JTextField showTime=new JTextField("7:00 PM",10), seat=new JTextField(7), search=new JTextField(15);
        private final JSpinner datePicker=new JSpinner(new SpinnerDateModel());
        private final DefaultTableModel tableModel=model("Ticket ID","Customer","Movie","Show Date","Show Time","Seat","Booked On");
        private final JTable table=table(tableModel);
        private int selectedId=-1;
        TicketPanel() {
            datePicker.setEditor(new JSpinner.DateEditor(datePicker,"yyyy-MM-dd"));
            JPanel form=new JPanel(new GridBagLayout());
            form.setBorder(BorderFactory.createTitledBorder("Ticket Booking"));
            GridBagConstraints c=new GridBagConstraints();
            c.insets=new Insets(5,5,5,5);
            c.anchor=GridBagConstraints.WEST;
            field(form,c,0,"Customer:",customerBox);
            field(form,c,1,"Movie:",movieBox);
            field(form,c,2,"Show Date:",datePicker);
            field(form,c,3,"Show Time:",showTime);
            field(form,c,4,"Seat Number:",seat);
            JButton book=new JButton("Book Ticket"),update=new JButton("Update Selected"),cancel=new JButton("Cancel Ticket"),clear=new JButton("Clear");
            book.addActionListener(e->book());
            update.addActionListener(e->update());
            cancel.addActionListener(e->cancel());
            clear.addActionListener(e->clearForm());
            JPanel top=new JPanel(new BorderLayout());
            top.add(form,BorderLayout.CENTER);
            top.add(buttons(book,update,cancel,clear),BorderLayout.SOUTH);
            JPanel find=new JPanel(new FlowLayout(FlowLayout.LEFT));
            find.add(new JLabel("Search customer/movie:"));
            find.add(search);
            JButton b=new JButton("Search");
            b.addActionListener(e->refresh());
            find.add(b);
            search.addActionListener(e->refresh());
            // Put ticket form and search controls in one top section.
            JPanel northPanel = new JPanel(new BorderLayout(5, 5));
            northPanel.add(top, BorderLayout.CENTER);
            northPanel.add(find, BorderLayout.SOUTH);
            // The ticket table fills the available center area.
            add(northPanel, BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
            table.setPreferredScrollableViewportSize(new Dimension(900, 300));
            table.getSelectionModel().addListSelectionListener(e-> {
                if(!e.getValueIsAdjusting()&&table.getSelectedRow()>=0)loadSelected();
            });
        }
        private void field(JPanel p,GridBagConstraints c,int row,String label,Component comp) {
            c.gridx=0;
            c.gridy=row;
            p.add(new JLabel(label),c);
            c.gridx=1;
            p.add(comp,c);
        }
        // Loads customer/movie names into the two drop-down lists.
        // The IDs are retained internally so names can safely be changed.
        void refreshChoices() {
            Object oldC=customerBox.getSelectedItem(),oldM=movieBox.getSelectedItem();
            customerBox.removeAllItems();
            for(Customer x:store.customers)customerBox.addItem(new CustomerChoice(x.id,x.fullName));
            movieBox.removeAllItems();
            for(Movie x:store.movies)movieBox.addItem(new MovieChoice(x.id,x.title));
            if(oldC!=null)for(int i=0;i<customerBox.getItemCount();i++)if(customerBox.getItemAt(i).id==((CustomerChoice)oldC).id)customerBox.setSelectedIndex(i);
            if(oldM!=null)for(int i=0;i<movieBox.getItemCount();i++)if(movieBox.getItemAt(i).id==((MovieChoice)oldM).id)movieBox.setSelectedIndex(i);
        }
        // Converts the Swing date spinner value into Java's LocalDate type.
        private LocalDate selectedDate() {
            return ((java.util.Date)datePicker.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        // Prevents two active tickets for the same movie/date/time/seat.
        private boolean seatTaken(int movieId,LocalDate date,String time,String seatNo,int exclude) {
            return store.tickets.stream().anyMatch(t->t.movieId==movieId&&t.showDate.date.equals(date)&&t.showTime.equalsIgnoreCase(time)&&t.seatNumber.equalsIgnoreCase(seatNo)&&t.id!=exclude);
        }
        // Creates a ticket after checking required fields and seat availability.
        private void book() {
            CustomerChoice c=(CustomerChoice)customerBox.getSelectedItem();
            MovieChoice m=(MovieChoice)movieBox.getSelectedItem();
            String time=showTime.getText().trim(),s=seat.getText().trim().toUpperCase();
            if(c==null||m==null||time.isEmpty()||s.isEmpty()) {
                message("Add/select a customer and movie, then complete all fields.");
                return;
            }
            if(seatTaken(m.id,selectedDate(),time,s,-1)) {
                message("This seat is already booked for this movie, date and show time.");
                return;
            }
            store.tickets.add(new Ticket(store.nextTicketId++,c.id,m.id,new BookingDate(selectedDate()),time,s,new BookingDate(LocalDate.now())));
            store.saveTickets();
            clearForm();
            refresh();
            reportPanel.refresh();
        }
        // Edits an existing booking; exclude its own ID during seat checking.
        private void update() {
            if(selectedId<0) {
                message("Select a ticket first.");
                return;
            }
            CustomerChoice c=(CustomerChoice)customerBox.getSelectedItem();
            MovieChoice m=(MovieChoice)movieBox.getSelectedItem();
            String time=showTime.getText().trim(),s=seat.getText().trim().toUpperCase();
            if(c==null||m==null||time.isEmpty()||s.isEmpty()) {
                message("Complete all ticket fields.");
                return;
            }
            if(seatTaken(m.id,selectedDate(),time,s,selectedId)) {
                message("That seat is already booked for this show.");
                return;
            }
            Ticket t=store.findTicket(selectedId);
            if(t!=null) {
                t.customerId=c.id;
                t.movieId=m.id;
                t.showDate=new BookingDate(selectedDate());
                t.showTime=time;
                t.seatNumber=s;
                store.saveTickets();
                refresh();
                reportPanel.refresh();
            }
        }
        // Confirms cancellation, then removes the selected ticket record.
        private void cancel() {
            if(selectedId<0) {
                message("Select a ticket first.");
                return;
            }
            if(JOptionPane.showConfirmDialog(this,"Cancel selected ticket?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            store.tickets.removeIf(t->t.id==selectedId);
            store.saveTickets();
            clearForm();
            refresh();
            reportPanel.refresh();
        }
        private void loadSelected() {
            int r=table.getSelectedRow();
            selectedId=Integer.parseInt(table.getValueAt(r,0).toString());
            Ticket t=store.findTicket(selectedId);
            if(t==null)return;
            for(int i=0;i<customerBox.getItemCount();i++)if(customerBox.getItemAt(i).id==t.customerId)customerBox.setSelectedIndex(i);
            for(int i=0;i<movieBox.getItemCount();i++)if(movieBox.getItemAt(i).id==t.movieId)movieBox.setSelectedIndex(i);
            datePicker.setValue(java.util.Date.from(t.showDate.date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
            showTime.setText(t.showTime);
            seat.setText(t.seatNumber);
        }
        private void clearForm() {
            customerBox.setSelectedIndex(-1);
            movieBox.setSelectedIndex(-1);
            datePicker.setValue(new java.util.Date());
            showTime.setText("7:00 PM");
            seat.setText("");
            selectedId=-1;
            table.clearSelection();
        }
        void refresh() {
            tableModel.setRowCount(0);
            String q=search.getText().trim().toLowerCase();
            store.tickets.stream().sorted(Comparator.comparingInt((Ticket t)->t.id).reversed()).forEach(t-> {
                Customer c=store.findCustomer(t.customerId);Movie m=store.findMovie(t.movieId);
                String cn=c==null?"[deleted]":c.fullName,mn=m==null?"[deleted]":m.title;
                if((cn+" "+mn).toLowerCase().contains(q))tableModel.addRow(new Object[] {
                    t.id,cn,mn,t.showDate,t.showTime,t.seatNumber,t.bookedOn
                });
            });
        }
        private class CustomerChoice  {
            int id;
            String name;
            CustomerChoice(int i,String n) {
                id=i;
                name=n;
            }
            public String toString() {
                return name+" (ID "+id+")";
            }
        }
        private class MovieChoice  {
            int id;
            String name;
            MovieChoice(int i,String n) {
                id=i;
                name=n;
            }
            public String toString() {
                return name+" (ID "+id+")";
            }
        }
    }
    /**
     * Reports Form:
     * Shows record counts and ticket revenue grouped by movie.
     */
    /** Report screen: calculates ticket totals and revenue grouped by movie. */
    private class ReportPanel extends BasePanel  {
        private final JLabel movies=new JLabel(),customers=new JLabel(),tickets=new JLabel(),revenue=new JLabel();
        private final DefaultTableModel reportModel=model("Movie","Tickets Sold","Revenue");
        ReportPanel() {
            JPanel summary=new JPanel(new GridLayout(1,4,12,12));
            summary.setBorder(BorderFactory.createTitledBorder("Summary"));
            summary.add(movies);
            summary.add(customers);
            summary.add(tickets);
            summary.add(revenue);
            JButton refresh=new JButton("Refresh Report");
            refresh.addActionListener(e->refresh());
            JPanel top=new JPanel(new BorderLayout());
            top.add(summary,BorderLayout.CENTER);
            top.add(refresh,BorderLayout.SOUTH);
            add(top,BorderLayout.NORTH);
            add(new JScrollPane(table(reportModel)),BorderLayout.CENTER);
            refresh();
        }
        void refresh() {
            movies.setText("Movies: "+store.movies.size());
            customers.setText("Customers: "+store.customers.size());
            tickets.setText("Tickets sold: "+store.tickets.size());
            BigDecimal total=BigDecimal.ZERO;
            reportModel.setRowCount(0);
            for(Movie m:store.movies) {
                long count=store.tickets.stream().filter(t->t.movieId==m.id).count();
                BigDecimal amount=m.ticketPrice.multiply(BigDecimal.valueOf(count));
                total=total.add(amount);
                reportModel.addRow(new Object[] {
                    m.title,count,amount
                });
            }
            revenue.setText("Total revenue: "+total);
        }
    }
    /**
     * File-based data layer.
     * Each list is serialized to its own .dat file; no MySQL/database server
     * is required. IDs are recalculated from saved records at startup.
     */
    /** File persistence layer: each entity list is saved in its own serialized file. */
    private static class DataStore  {
        List<Movie> movies=load("movies.dat");
        List<Customer> customers=load("customers.dat");
        List<Ticket> tickets=load("tickets.dat");
        int nextMovieId=nextId(movies.stream().map(x->x.id).toList());
        int nextCustomerId=nextId(customers.stream().map(x->x.id).toList());
        int nextTicketId=nextId(tickets.stream().map(x->x.id).toList());
        private static int nextId(List<Integer> ids) {
            return ids.stream().mapToInt(i->i).max().orElse(0)+1;
        }
        // Reads a serialized List from disk. A missing file means no saved data yet.
        @SuppressWarnings("unchecked") private static <T> List<T> load(String file) {
            try(ObjectInputStream in=new ObjectInputStream(new FileInputStream(file))) {
                return (List<T>)in.readObject();
            } catch(FileNotFoundException e) {
                return new ArrayList<>();
            } catch(Exception e) {
                JOptionPane.showMessageDialog(null,"Could not read "+file+". Starting with an empty list.");
                return new ArrayList<>();
            }
        }
        // Writes one list to its corresponding file using ObjectOutputStream.
        private void save(String file,Object data) {
            try(ObjectOutputStream out=new ObjectOutputStream(new FileOutputStream(file))) {
                out.writeObject(data);
            } catch(IOException e) {
                JOptionPane.showMessageDialog(null,"Could not save "+file+": "+e.getMessage());
            }
        }
        void saveMovies() {
            save("movies.dat",movies);
        }
        void saveCustomers() {
            save("customers.dat",customers);
        }
        void saveTickets() {
            save("tickets.dat",tickets);
        }
        void saveAll() {
            saveMovies();
            saveCustomers();
            saveTickets();
        }
        Movie findMovie(int id) {
            return movies.stream().filter(x->x.id==id).findFirst().orElse(null);
        }
        Customer findCustomer(int id) {
            return customers.stream().filter(x->x.id==id).findFirst().orElse(null);
        }
        Ticket findTicket(int id) {
            return tickets.stream().filter(x->x.id==id).findFirst().orElse(null);
        }
    }
    // Enum limits movie genres to a known set of valid values.
    // Enum gives the movie genre a controlled set of allowed values.
    enum MovieGenre  {
        ACTION, COMEDY, DRAMA, HORROR, ROMANCE, SCI_FI, ANIMATION
    }
    // Custom serializable date class required by the project specification.
    // Serializable date wrapper used by Ticket records.
    static class BookingDate implements Serializable  {
        private static final long serialVersionUID=1L;
        final LocalDate date;
        BookingDate(LocalDate date) {
            this.date=date;
        }
        @Override public String toString() {
            return date.toString();
        }
    }
    // Entity 1: a movie available for ticket booking.
    // Entity: one movie can be referenced by many ticket bookings.
    static class Movie implements Serializable  {
        private static final long serialVersionUID=1L;
        int id;
        String title;
        MovieGenre genre;
        int durationMinutes;
        BigDecimal ticketPrice;
        Movie(int id,String title,MovieGenre genre,int duration,BigDecimal price) {
            this.id=id;
            this.title=title;
            this.genre=genre;
            this.durationMinutes=duration;
            this.ticketPrice=price;
        }
    }
    // Entity 2: a customer who can book one or more tickets.
    // Entity: one customer can make many ticket bookings.
    static class Customer implements Serializable  {
        private static final long serialVersionUID=1L;
        int id;
        String fullName;
        String phone;
        String email;
        Customer(int id,String name,String phone,String email) {
            this.id=id;
            this.fullName=name;
            this.phone=phone;
            this.email=email;
        }
    }
    // Link entity: connects a Customer ID with a Movie ID and show details.
    // Link entity: connects one customer to one movie for a particular show.
    static class Ticket implements Serializable  {
        private static final long serialVersionUID=1L;
        int id;
        int customerId;
        int movieId;
        BookingDate showDate;
        String showTime;
        String seatNumber;
        BookingDate bookedOn;
        Ticket(int id,int customerId,int movieId,BookingDate date,String time,String seat,BookingDate bookedOn) {
            this.id=id;
            this.customerId=customerId;
            this.movieId=movieId;
            this.showDate=date;
            this.showTime=time;
            this.seatNumber=seat;
            this.bookedOn=bookedOn;
        }
    }
    // Starts Swing on the Event Dispatch Thread, as recommended for Swing apps.
    public static void main(String[] args)  {
        SwingUtilities.invokeLater(() -> new MovieTheaterApp().setVisible(true));
    }
}
