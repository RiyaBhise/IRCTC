package ticket.booking.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ticket.booking.entites.User;
import ticket.booking.util.UserServiceUtil;
import ticket.booking.entites.Train;
import java.io.*;
import ticket.booking.entites.Ticket;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class UserBookingService
{
    private User user;

    private List<User> userList=new ArrayList<>();

    private final ObjectMapper objectMapper=new ObjectMapper();

    private static final String USERS_PATH="app/src/main/java//ticket/booking/localDb/users.json";

    public UserBookingService(User user1) throws IOException
    {
        this.user= user1;  //user will give info if he has logged in
         loadUsers();
    }

    public UserBookingService() throws IOException
    {
        loadUsers();
    }

    public List<User> loadUsers() throws IOException
    {
        File users=new File("app/src/main/java/ticket/booking/localDb/users.json");           //loads user present in db
        return objectMapper.readValue(users, new TypeReference<List<User>>() {});
    }


//    public Boolean loginUser()
//    {
//        Optional<User> foundUser = userList.stream().filter(user1-> {
//            return user1.getName().equals(user.getName()) && UserServiceUtil.checkPassword(user.getPassword(),user1.getHashedPassword())
//        ;}).findFirst();
//
//        return  foundUser.isPresent();
//    }
    public Optional<User> loginUser(String name, String password)
    {
        return userList.stream()
                .filter(user1 -> user1.getName().equals(name) && UserServiceUtil.checkPassword(password, user1.getHashedPassword()))
                .findFirst();
    }

    public Boolean signUp(User user1)
    {
        try
        {
            userList.add(user1);
            saveUserListToFile();
            return Boolean.TRUE;

        } catch (IOException ex)
        {
            return  Boolean.FALSE;
        }

    }
    private  void saveUserListToFile() throws IOException
    {
        File usersFile =new File(USERS_PATH);
        objectMapper.writeValue(usersFile,userList); // serialization (user list into file)
    }
    public void fetchBookings()
    {
        if (user == null) {
            System.out.println("You are not logged in.");
            return;
        }

        try {
            this.userList = loadUsers();
        } catch (IOException e) {
            System.out.println("Failed to load users.");
            return;
        }

        Optional<User> userFetched = userList.stream()
                .filter(user1 -> user1.getUserId().equals(user.getUserId()))
                .findFirst();

        if (userFetched.isPresent()) {
            this.user = userFetched.get();
            user.printTickets();
        } else {
            System.out.println("No matching user found.");
        }
    }

    public Boolean cancelBooking(String ticketId)
    {

        Scanner s = new Scanner(System.in);
        System.out.println("Enter the ticket id to cancel");
        ticketId = s.next();

        if (ticketId == null || ticketId.isEmpty()) {
            System.out.println("Ticket ID cannot be null or empty.");
        return Boolean.FALSE;
    }

        String finalTicketId1 = ticketId;  //Because strings are immutable
        boolean removed = user.getTicketBooked().removeIf(ticket -> ticket.getTicketId().equals(finalTicketId1));

        String finalTicketId = ticketId;
        user.getTicketBooked().removeIf(Ticket -> Ticket.getTicketId().equals(finalTicketId));
        if (removed) {
            System.out.println("Ticket with ID " + ticketId + " has been canceled.");
            return Boolean.TRUE;
        }else{
            System.out.println("No ticket found with ID " + ticketId);
            return Boolean.FALSE;
        }
    }


    public List<Train> getTrains(String source, String destination){
        try{
            TrainService trainService = new TrainService();
            return trainService.searchTrains(source, destination);
        }catch(IOException ex){
            return new ArrayList<>();
        }
    }

    public List<List<Integer>> fetchSeats(Train train){
        return train.getSeats();
    }

    private void updateUserInUserList(User updatedUser) throws IOException {
        // Reload user list to get the latest version
        this.userList = loadUsers();

        for (int i = 0; i < userList.size(); i++) {
            if (userList.get(i).getUserId().equals(updatedUser.getUserId())) {
                userList.set(i, updatedUser);
                break;
            }
        }

        saveUserListToFile(); // persist updated user list
    }
    public Boolean bookTrainSeat(Train train, int row, int seat) {
        try {
            TrainService trainService = new TrainService();
            List<List<Integer>> seats = train.getSeats();

            if (row >= 0 && row < seats.size() && seat >= 0 && seat < seats.get(row).size()) {
                if (seats.get(row).get(seat) == 0) {
                    // ✅ Mark seat as booked
                    seats.get(row).set(seat, 1);
                    train.setSeats(seats);
                    trainService.addTrain(train);

                    // ✅ Create and add ticket
                    Ticket ticket = new Ticket();
                    ticket.setTicketId(UUID.randomUUID().toString());
                    ticket.setUserId(user.getUserId());  // from user object
                    ticket.setTrain(train);
                    ticket.setSource(train.getStations().get(0));  // optional: get source from booking context
                    ticket.setDestination(train.getStations().get(train.getStations().size() - 1));  // same
                    ticket.setDateOfTravel(new Date());  // current date — you can replace it with a specific one

                    // ✅ Add ticket to the user
                    user.getTicketBooked().add(ticket);

                    // ✅ Update user in user list and save
                    updateUserInUserList(user);

                    return true;
                } else {
                    return false; // Seat already booked
                }
            } else {
                return false; // Invalid row or column
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            return false;
        }
    }




}