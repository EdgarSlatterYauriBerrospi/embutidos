package com.caceres.embutidos.dto;

import java.util.List;

public record NotificationInbox(List<NotificationResponse> items, boolean hasMore,
                                long through, long unseen, long unread) {}
