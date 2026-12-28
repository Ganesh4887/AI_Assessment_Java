package com.example.waitlist;

@FunctionalInterface
public interface PrerequisitePolicy {

    boolean satisfiesPrerequisites(String learnerId);
}
