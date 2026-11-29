import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { describe, expect, it, vi } from "vitest";
import { goalFormSchema, contributionFormSchema, passwordChangeSchema } from "@/lib/validation";
import { GoalDialog } from "@/components/savings/goal-dialog";
import { ContributionDialog } from "@/components/savings/contribution-dialog";
import { MoneyDisplayContext, useMoney } from "@/components/common/money-preferences";
import { api, ApiError } from "@/lib/api";
const invalidate=vi.fn().mockResolvedValue(undefined);
vi.mock("@/hooks/use-finance",()=>({useFinance:()=>({prefix:[7,"finance"],enabled:true,invalidate})}));
function wrapper({children}:{children:React.ReactNode}) { return <QueryClientProvider client={new QueryClient({defaultOptions:{queries:{retry:false},mutations:{retry:false}}})}>{children}</QueryClientProvider>; }
const goal={id:2,name:"Emergency",targetAmount:"100.00",savedAmount:"40.00",remainingAmount:"60.00",progressPercentage:"40.00",targetDate:"2028-02-29",description:"",status:"ACTIVE" as const};
describe("advanced feature validation and forms",()=>{
 it("rejects impossible dates, zero or imprecise savings targets",()=>{
  const input={name:"Goal",targetAmount:"1.00",targetDate:"2028-02-29",description:""};
  expect(goalFormSchema.safeParse(input).success).toBe(true);
  for(const targetAmount of ["0","-1","1.001"])expect(goalFormSchema.safeParse({...input,targetAmount}).success).toBe(false);
  expect(goalFormSchema.safeParse({...input,targetDate:"2027-02-29"}).success).toBe(false);
 });
 it("requires positive allocations and a different confirmed strong password",()=>{
  expect(contributionFormSchema.safeParse({kind:"WITHDRAWAL",amount:"0",note:""}).success).toBe(false);
  const input={currentPassword:"Strong!Password123",newPassword:"Another!Password123",confirmPassword:"Another!Password123"};
  expect(passwordChangeSchema.safeParse(input).success).toBe(true);
  expect(passwordChangeSchema.safeParse({...input,confirmPassword:"bad"}).success).toBe(false);
  expect(passwordChangeSchema.safeParse({...input,currentPassword:input.newPassword}).success).toBe(false);
 });
 it("submits the exact large target string and invalidates finance views",async()=>{
  const save=vi.spyOn(api,"saveGoal").mockResolvedValue(goal); const close=vi.fn();
  render(<GoalDialog onClose={close} />,{wrapper});const actor=userEvent.setup();
  await actor.type(screen.getByLabelText("Goal name"),"Big goal");
  await actor.type(screen.getByLabelText("Target amount (MYR)"),"99999999999999999.99");
  await actor.click(screen.getByRole("button",{name:"Create goal"}));
  await waitFor(()=>expect(save).toHaveBeenCalledWith(expect.objectContaining({targetAmount:"99999999999999999.99"}),undefined));
  await waitFor(()=>expect(close).toHaveBeenCalled());save.mockRestore();
 });
 it("shows rejected withdrawal errors while preserving history",async()=>{
  const history=vi.spyOn(api,"history").mockResolvedValue({content:[],page:0,size:10,totalElements:0,totalPages:0});
  const allocate=vi.spyOn(api,"allocate").mockRejectedValue(new ApiError(400,"Withdrawal cannot exceed the amount saved"));
  render(<ContributionDialog goal={goal} onClose={vi.fn()} />,{wrapper}); const actor=userEvent.setup();
  await actor.selectOptions(screen.getByLabelText("Activity"),"WITHDRAWAL");
  await actor.type(screen.getByLabelText("Allocation amount (MYR)"),"99");
  await actor.click(screen.getByRole("button",{name:"Record activity"}));
  expect(await screen.findByText("Withdrawal cannot exceed the amount saved")).toBeInTheDocument();
  expect(screen.getByText("No allocations yet")).toBeInTheDocument();history.mockRestore();allocate.mockRestore();
 });
 it("formats exact MYR cents using the saved display preference",()=>{
  function Amount(){const money=useMoney();return <p>{money("99999999999999999.99")}</p>;}
  render(<MoneyDisplayContext.Provider value="CODE"><Amount /></MoneyDisplayContext.Provider>);
  expect(screen.getByText(/MYR.*99,999,999,999,999,999\.99/)).toBeInTheDocument();
 });
});
