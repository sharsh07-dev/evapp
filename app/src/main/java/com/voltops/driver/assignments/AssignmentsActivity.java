package com.voltops.driver.assignments;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.adapters.AssignmentAdapter;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityAssignmentsBinding;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.routes.RouteDetailsActivity;
import com.voltops.driver.ui.BottomNavHelper;
import com.voltops.driver.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class AssignmentsActivity extends AppCompatActivity {
    private ActivityAssignmentsBinding binding;
    private DriverRepository repository;
    private AssignmentAdapter adapter;
    private List<Assignment> allAssignments = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAssignmentsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_assignments);

        adapter = new AssignmentAdapter(new AssignmentAdapter.Listener() {
            @Override
            public void onAccept(Assignment assignment) {
                repository.acceptAssignment(assignment.assignmentId, (ok, message) ->
                        Toast.makeText(AssignmentsActivity.this, message, Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onOpenRoute(Assignment assignment) {
                Intent i = new Intent(AssignmentsActivity.this, RouteDetailsActivity.class);
                i.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignment.assignmentId);
                startActivity(i);
            }

            @Override
            public void onReportIssue(Assignment assignment) {
                showIssueDialog(assignment);
            }
        });

        binding.rvAssignments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAssignments.setAdapter(adapter);

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> applyFilter());

        repository.getAssignmentsLive().observe(this, list -> {
            allAssignments = list != null ? list : new ArrayList<>();
            applyFilter();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_assignments);
    }

    private void applyFilter() {
        int checkedId = binding.chipGroupFilter.getCheckedChipId();
        List<Assignment> filtered = new ArrayList<>();
        for (Assignment a : allAssignments) {
            if (checkedId == R.id.chipActive) {
                if (Constants.ASSIGNMENT_NEW.equals(a.status)
                        || Constants.ASSIGNMENT_ACCEPTED.equals(a.status)
                        || Constants.ASSIGNMENT_IN_PROGRESS.equals(a.status)) {
                    filtered.add(a);
                }
            } else if (checkedId == R.id.chipCompleted) {
                if (Constants.ASSIGNMENT_COMPLETED.equals(a.status)) {
                    filtered.add(a);
                }
            } else {
                filtered.add(a);
            }
        }
        adapter.submitList(filtered);
        binding.tvEmptyAssignments.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showIssueDialog(Assignment assignment) {
        final String[] reasons = {"Vehicle issue", "Excess cargo weight", "Road blocked / Weather", "Customer time window conflict"};
        final int[] selected = {0};
        EditText notes = new EditText(this);
        notes.setHint("Optional details for dispatcher");
        notes.setPadding(48, 24, 48, 24);

        new AlertDialog.Builder(this)
                .setTitle("Report Issue: " + assignment.assignmentId)
                .setSingleChoiceItems(reasons, 0, (d, which) -> selected[0] = which)
                .setPositiveButton("Send Alert", (d, w) -> {
                    String reason = reasons[selected[0]];
                    repository.reportOperationalIssue("ASSIGNMENT_ISSUE", assignment.assignmentId,
                            null, reason, "Driver reported issue on " + assignment.assignmentId + ": " + reason,
                            (ok, msg) -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
