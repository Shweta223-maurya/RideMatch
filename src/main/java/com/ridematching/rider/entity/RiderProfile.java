package com.ridematching.rider.entity;

import com.ridematching.common.entity.BaseEntity;
import com.ridematching.user.entity.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "rider_profiles")
public class RiderProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    protected RiderProfile() {
    }

    public RiderProfile(User user) {
        this.user = user;
    }

    public User getUser() {
        return user;
    }
}
