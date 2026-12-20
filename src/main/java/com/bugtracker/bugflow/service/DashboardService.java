package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.ApiDtos.DashboardView;
import com.bugtracker.bugflow.dto.ApiDtos.MonthlyTrend;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectProgress;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectView;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.enums.TicketPriority;
import com.bugtracker.bugflow.enums.TicketStatus;
import com.bugtracker.bugflow.repository.ProjectRepository;
import com.bugtracker.bugflow.repository.TicketRepository;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
	private final ProjectService projectService;
	private final TicketRepository tickets;
	private final ProjectRepository projects;

	public DashboardService(ProjectService projectService, TicketRepository tickets, ProjectRepository projects) {
		this.projectService = projectService;
		this.tickets = tickets;
		this.projects = projects;
	}

	@Transactional(readOnly = true)
	public DashboardView get(String email, Set<RoleName> roles) {
		List<ProjectView> visibleProjects = projectService.list(email, roles.contains(RoleName.ADMIN), null,
				PageRequest.of(0, 100)).getContent();
		Set<UUID> ids = visibleProjects.stream().map(ProjectView::id).collect(java.util.stream.Collectors.toSet());
		Map<String, Long> statusCounts = new java.util.LinkedHashMap<>();
		for (TicketStatus status : TicketStatus.values()) {
			statusCounts.put(status.name(), ids.isEmpty() ? 0 : tickets.countByProjectIdInAndStatus(ids, status));
		}
		Map<String, Long> priorityCounts = new java.util.LinkedHashMap<>();
		for (TicketPriority priority : TicketPriority.values()) {
			priorityCounts.put(priority.name(), ids.isEmpty() ? 0
					: tickets.countByProjectIdInAndPriorityIn(ids, List.of(priority)));
		}
		List<ProjectProgress> progress = visibleProjects.stream().map(project -> {
			long total = tickets.countByProjectId(project.id());
			return new ProjectProgress(project.id(), project.name(), total,
					tickets.countByProjectIdAndStatus(project.id(), TicketStatus.DONE));
		}).toList();
		List<MonthlyTrend> trends = java.util.stream.IntStream.range(0, 6)
				.mapToObj(offset -> {
					YearMonth month = YearMonth.now(ZoneOffset.UTC).minusMonths(5L - offset);
					Instant start = month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
					Instant end = month.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
					long count = ids.isEmpty() ? 0 : tickets.countByProjectIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(ids, start, end);
					return new MonthlyTrend(month.toString(), count);
				}).toList();
		long totalTickets = ids.isEmpty() ? 0 : tickets.countByProjectIdIn(ids);
		long openTickets = ids.isEmpty() ? 0 : tickets.countByProjectIdInAndStatusNot(ids, TicketStatus.DONE);
		long completed = statusCounts.get(TicketStatus.DONE.name());
		long highPriority = ids.isEmpty() ? 0 : tickets.countByProjectIdInAndPriorityIn(
				ids, List.of(TicketPriority.HIGH, TicketPriority.CRITICAL));
		long overdue = ids.isEmpty() ? 0 : tickets.countByProjectIdInAndDueDateBeforeAndStatusNot(ids,
				java.time.LocalDate.now(ZoneOffset.UTC), TicketStatus.DONE);
		long assigned = ids.isEmpty() ? 0 : tickets.countByProjectIdInAndAssigneeEmailAndStatusNot(
				ids, email, TicketStatus.DONE);
		return new DashboardView(visibleProjects.size(), totalTickets, openTickets, completed,
				highPriority, overdue, assigned, statusCounts, priorityCounts, progress, trends);
	}
}
