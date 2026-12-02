package com.srms.booking.service;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.srms.booking.event.BookingEvent;
import com.srms.notification.service.NotificationService;
import com.srms.user.entity.RoleName;

/** Sends in-app notifications for booking events (runs in the same transaction as the booking change). */
@Component
public class BookingNotifier {

    private final NotificationService notifications;

    public BookingNotifier(NotificationService notifications) {
        this.notifications = notifications;
    }

    @EventListener
    public void on(BookingEvent event) {
        String guestLink = "/guest/bookings/" + event.bookingId();
        String adminLink = "/admin/bookings/" + event.bookingId();
        String what = event.reference() + " (room " + event.roomNumber() + ", " + event.checkIn() + " to " + event.checkOut() + ")";
        switch (event.type()) {
            case CREATED -> {
                notifications.notifyRole(RoleName.ADMIN, "New booking request", what, adminLink);
                notifications.notifyUser(event.guestUserId(), "Booking request received",
                        "We received " + what + ". You'll be notified when it is reviewed.", guestLink);
            }
            case CONFIRMED -> notifications.notifyUser(event.guestUserId(), "Booking confirmed",
                    what + " is confirmed. Your invoice is ready.", guestLink);
            case REJECTED -> notifications.notifyUser(event.guestUserId(), "Booking not approved", what
                    + (event.note() == null ? "" : ". Reason: " + event.note()), guestLink);
            case CANCELLED -> {
                notifications.notifyUser(event.guestUserId(), "Booking cancelled", what + " was cancelled.", guestLink);
                notifications.notifyRole(RoleName.ADMIN, "Booking cancelled", what, adminLink);
            }
            case CHECKED_IN -> notifications.notifyUser(event.guestUserId(), "Welcome!",
                    "You are checked in for " + what + ". You can now request resort services.", guestLink);
            case CHECKED_OUT -> notifications.notifyUser(event.guestUserId(), "Thank you for staying with us",
                    "You are checked out. Please leave a review of your stay.", guestLink);
        }
    }
}
