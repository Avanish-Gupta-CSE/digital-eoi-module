package com.uco.eoi.web;

import com.uco.eoi.auth.HrmsLookupService;
import com.uco.eoi.auth.StaffPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.SessionAttribute;

/** Gives every page the officer's branch name and region, shown in the header profile card. */
@ControllerAdvice
public class ProfileAdvice {

    private final HrmsLookupService hrms;

    public ProfileAdvice(HrmsLookupService hrms) {
        this.hrms = hrms;
    }

    @ModelAttribute("branch")
    public HrmsLookupService.Branch branch(
            @SessionAttribute(name = "staff", required = false) StaffPrincipal staff) {
        return staff == null ? null : hrms.branchOf(staff.solId());
    }
}
